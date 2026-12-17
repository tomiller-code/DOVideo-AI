package com.example.server.service;

import com.example.server.dto.VideoChunk;
import com.example.server.dto.VideoContext;
import com.example.server.utils.DeepSeekUtils;
import com.example.server.utils.EmbeddingUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** 将长视频整理成可持久化、可检索的五分钟知识块。 */
@Service
public class VideoChunkingService {

  private static final long CHUNK_MS = 5 * 60 * 1000L;

  private final DeepSeekUtils deepSeekUtils;
  private final EmbeddingUtils embeddingUtils;
  private final AgentTelemetry telemetry;

  public VideoChunkingService(
      DeepSeekUtils deepSeekUtils, EmbeddingUtils embeddingUtils, AgentTelemetry telemetry) {
    this.deepSeekUtils = deepSeekUtils;
    this.embeddingUtils = embeddingUtils;
    this.telemetry = telemetry;
  }

  /** degraded = 至少一块用了降级结果（摘要失败截取原文，或没有拿到向量）。降级块能支撑本次检索，但不该被持久化复用，否则依赖恢复后也会一直用着残缺的索引。 */
  public record ChunkBuild(List<VideoChunk> chunks, boolean degraded) {}

  public List<VideoChunk> build(List<VideoContext.VideoSegment> segments) {
    return buildIndex(segments).chunks();
  }

  public ChunkBuild buildIndex(List<VideoContext.VideoSegment> segments) {
    if (segments.isEmpty()) return new ChunkBuild(List.of(), false);

    List<VideoContext.VideoSegment> orderedSegments =
        segments.stream()
            .filter(Objects::nonNull)
            .sorted(Comparator.comparingLong(VideoContext.VideoSegment::startMs))
            .toList();
    if (orderedSegments.isEmpty()) return new ChunkBuild(List.of(), false);

    List<VideoChunk> chunks = new ArrayList<>();
    boolean degraded = false;
    int cursor = 0;
    while (cursor < orderedSegments.size()) {
      long start = orderedSegments.get(cursor).startMs() / CHUNK_MS * CHUNK_MS;
      long end = start + CHUNK_MS;
      int first = cursor;
      while (cursor < orderedSegments.size() && orderedSegments.get(cursor).startMs() < end) {
        cursor++;
      }
      List<VideoContext.VideoSegment> rawSegments = orderedSegments.subList(first, cursor);

      VideoChunk.ChunkSummary summary = summarize(rawSegments);
      if (summary == null) {
        degraded = true;
        summary = fallbackSummary(rawSegments);
      }
      List<String> keywords = normalizeTexts(summary.keywords());
      String embeddingText = summary.segmentSummary() + "\n" + String.join(" ", keywords);
      List<Double> embedding = embed(embeddingText);
      if (embedding.isEmpty()) degraded = true;
      chunks.add(
          new VideoChunk(start, end, summary.segmentSummary(), keywords, rawSegments, embedding));
    }
    return new ChunkBuild(chunks, degraded);
  }

  /** 摘要失败返回 null，由调用方降级；预算耗尽不是依赖故障，原样抛出让 Agent 终止。 */
  private VideoChunk.ChunkSummary summarize(List<VideoContext.VideoSegment> segments) {
    try {
      return deepSeekUtils.summarizeChunk(segments);
    } catch (RuntimeException e) {
      if (isDeadlineExceeded(e)) throw e;
      telemetry.incrementCurrent("summaryFallbacks", 1);
      return null;
    }
  }

  private VideoChunk.ChunkSummary fallbackSummary(List<VideoContext.VideoSegment> segments) {
    String rawText =
        segments.stream()
            .map(
                segment ->
                    segment.transcript()
                        + " "
                        + String.join(" ", normalizeTexts(segment.ocrTexts())))
            .filter(text -> !text.isBlank())
            .collect(java.util.stream.Collectors.joining(" "));
    String summary = rawText.length() <= 500 ? rawText : rawText.substring(0, 500);
    return new VideoChunk.ChunkSummary(summary, List.of());
  }

  private List<Double> embed(String text) {
    try {
      List<Double> embedding = embeddingUtils.embed(text);
      return embedding == null ? List.of() : embedding;
    } catch (RuntimeException e) {
      if (isDeadlineExceeded(e)) throw e;
      telemetry.incrementCurrent("embeddingFallbacks", 1);
      return List.of();
    }
  }

  /** 模型调用会把截止异常包进 IllegalStateException，所以要沿 cause 链找。 */
  private static boolean isDeadlineExceeded(Throwable error) {
    Throwable current = error;
    for (int depth = 0; current != null && depth < 16; depth++) {
      if (current instanceof AgentExecutionBudget.DeadlineExceededException) return true;
      if (current.getCause() == current) break;
      current = current.getCause();
    }
    return false;
  }

  private List<String> normalizeTexts(List<String> values) {
    if (values == null) return List.of();
    return values.stream()
        .filter(Objects::nonNull)
        .map(String::trim)
        .filter(value -> !value.isBlank())
        .distinct()
        .toList();
  }
}
