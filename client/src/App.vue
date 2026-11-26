<template>
  <div class="app-stage">
    <div class="ambient-noise"></div>
    <div class="ambient-glow"></div>

    <header class="navbar">
      <div class="nav-content">
        <div class="brand">
          <span class="brand-do">DO</span>
          <span class="brand-video">Video</span>
          <span class="beta-badge">PRO</span>
        </div>

        <div class="nav-controls">
          <button v-if="!currentUser" class="auth-btn" @click="openAuthModal">
            <span class="btn-icon">
              <svg
                width="16"
                height="16"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"></path>
                <circle cx="12" cy="7" r="4"></circle>
              </svg>
            </span>
            登录 / 注册
          </button>

          <div v-else class="user-profile">
            <span class="user-name">{{ currentUser.nickname }}</span>
            <button class="logout-btn" @click="logout" title="退出登录" aria-label="退出登录">
              <svg
                width="16"
                height="16"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
              >
                <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"></path>
                <polyline points="16 17 21 12 16 7"></polyline>
                <line x1="21" y1="12" x2="9" y2="12"></line>
              </svg>
            </button>
          </div>

          <div
            class="status-pill"
            :class="{ 'is-active': uploading }"
            role="status"
            aria-live="polite"
          >
            <div class="status-dot"></div>
            <span class="status-text">{{ systemStatusText }}</span>
          </div>
        </div>
      </div>
    </header>

    <main class="main-container">
      <section class="hero-section">
        <h1 class="slogan-main">Decode your video</h1>
        <p class="slogan-sub">上传视频，告诉 Agent 你想要什么，得到带时间戳证据的结论</p>

        <div class="upload-wrapper">
          <input
            type="file"
            id="file-input"
            @change="handleFileChange"
            accept=".mp4,.mov,.mkv,.avi,.webm,.m4v"
            hidden
          />

          <div
            class="upload-magnet"
            :class="{ processing: uploading, 'is-dragover': isDragOver }"
            @dragenter.prevent="handleDragEnter"
            @dragover.prevent="isDragOver = true"
            @dragleave.prevent="handleDragLeave"
            @drop.prevent="handleDrop"
          >
            <div class="split-container" v-if="!uploading">
              <label for="file-input" class="skew-pane pane-local">
                <div class="pane-content unskew">
                  <div class="magnet-icon">
                    <svg
                      width="42"
                      height="42"
                      viewBox="0 0 24 24"
                      fill="none"
                      stroke="currentColor"
                      stroke-width="1.5"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    >
                      <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"></path>
                      <polyline points="17 8 12 3 7 8"></polyline>
                      <line x1="12" y1="3" x2="12" y2="15"></line>
                    </svg>
                  </div>
                  <span class="magnet-title">Local file</span>
                  <span class="magnet-desc">{{
                    isDragOver ? '松手上传' : '点击 / 拖拽本地文件'
                  }}</span>
                </div>
              </label>

              <div class="split-gap"></div>

              <div class="skew-pane pane-url">
                <div class="pane-content unskew">
                  <div class="magnet-icon">
                    <svg
                      width="42"
                      height="42"
                      viewBox="0 0 24 24"
                      fill="none"
                      stroke="currentColor"
                      stroke-width="1.5"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    >
                      <circle cx="12" cy="12" r="10"></circle>
                      <line x1="2" y1="12" x2="22" y2="12"></line>
                      <path
                        d="M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1 4-10z"
                      ></path>
                    </svg>
                  </div>
                  <span class="magnet-title">Web link</span>
                  <span class="magnet-desc">B站 / YouTube / 抖音</span>

                  <div class="url-input-box" @click.stop>
                    <input
                      v-model="videoUrl"
                      type="text"
                      inputmode="url"
                      autocomplete="off"
                      spellcheck="false"
                      placeholder="粘贴视频链接..."
                      aria-label="视频链接"
                      :disabled="uploading"
                      @keyup.enter="handleUrlUpload"
                    />
                    <button
                      class="url-go-btn"
                      :disabled="uploading"
                      @click="handleUrlUpload"
                      aria-label="解析视频链接"
                    >
                      <svg
                        width="16"
                        height="16"
                        viewBox="0 0 24 24"
                        fill="none"
                        stroke="currentColor"
                        stroke-width="3"
                        stroke-linecap="round"
                        stroke-linejoin="round"
                      >
                        <polyline points="9 18 15 12 9 6"></polyline>
                      </svg>
                    </button>
                  </div>
                </div>
              </div>
            </div>

            <div class="magnet-content busy" v-else>
              <div class="quantum-loader"></div>
              <span class="busy-text">{{ uploadProgress.label }}</span>
              <span v-if="uploadProgress.filename" class="busy-file">{{
                uploadProgress.filename
              }}</span>
              <div
                v-if="uploadProgress.percent !== null"
                class="upload-progress"
                role="progressbar"
                aria-label="视频上传进度"
                aria-valuemin="0"
                aria-valuemax="100"
                :aria-valuenow="uploadProgress.percent"
              >
                <span :style="{ width: `${uploadProgress.percent}%` }"></span>
              </div>
              <span v-if="uploadProgress.detail" class="busy-stat" aria-live="polite">{{
                uploadProgress.detail
              }}</span>
              <span v-if="uploadProgress.warning" class="busy-warning" role="status">{{
                uploadProgress.warning
              }}</span>
              <div v-if="uploadAbort" class="busy-actions">
                <button type="button" @click="cancelUpload">取消上传</button>
              </div>
            </div>

            <div class="border-glow"></div>
          </div>

          <div v-if="resumableFile && !uploading" class="upload-resume" role="status">
            <span>{{ resumeHint }}</span>
            <button type="button" @click="resumeUpload">继续上传</button>
            <button type="button" @click="discardResumableUpload">重新开始</button>
          </div>
        </div>
        <transition name="toast-pop">
          <div
            v-if="message"
            class="notification-bar"
            :class="{ error: messageIsError }"
            :role="messageIsError ? 'alert' : 'status'"
            :aria-live="messageIsError ? 'assertive' : 'polite'"
            :title="messageIsError ? '点击关闭这条提示' : null"
            @click="dismissMessage"
          >
            {{ message }}
          </div>
        </transition>
      </section>

      <section v-if="list.length > 0" class="workspace-section">
        <div class="section-header">
          <div class="library-title">
            <h3>视频资料库</h3>
            <div class="count-chip">{{ list.length }} 个视频</div>
          </div>
          <label class="library-search">
            <svg
              width="17"
              height="17"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
              stroke-linecap="round"
            >
              <circle cx="11" cy="11" r="8"></circle>
              <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
            </svg>
            <input
              v-model="searchQuery"
              type="search"
              placeholder="搜索视频名称"
              aria-label="搜索视频名称"
            />
          </label>
        </div>
        <div class="card-grid">
          <MediaCard
            v-for="item in visibleList"
            :key="item.id"
            :item="item"
            :task="activeTaskByMedia.get(String(item.id))"
            :deleting="deletingId === item.id"
            @delete="deleteItem"
            @download="downloadAudio"
            @transcribe="transcribe"
            @analyze="openAgent"
          />
        </div>
        <div v-if="visibleList.length === 0" class="library-empty">
          <p>没有找到“{{ searchQuery }}”</p>
          <button type="button" @click="searchQuery = ''">清除搜索</button>
        </div>
      </section>

      <div v-if="currentUser && (listError || !list.length)" class="library-empty" role="status">
        <p>
          {{
            listLoading
              ? '正在加载视频资料库…'
              : listError || '还没有视频，上传本地文件或粘贴视频链接即可开始分析。'
          }}
        </p>
        <button
          v-if="listError"
          type="button"
          :disabled="listLoading"
          @click="fetchList({ notify: true })"
        >
          重新加载
        </button>
      </div>

      <div class="sidebar-backdrop" v-if="sidebar.visible" @click="closeSidebar"></div>
      <div
        ref="sidebarPanel"
        class="sidebar-panel"
        :class="{ 'is-open': sidebar.visible }"
        :inert="!sidebar.visible"
        role="dialog"
        aria-modal="true"
        tabindex="-1"
        :aria-label="sidebar.title || '任务详情'"
        @keydown="trapPanelFocus($event, sidebarPanel)"
      >
        <div class="sidebar-header">
          <div class="sidebar-title">
            <span class="icon" v-if="sidebar.type === 'ai'">
              <svg
                width="24"
                height="24"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.5"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M2 12h2"></path>
                <path d="M20 12h2"></path>
                <path d="M12 2v2"></path>
                <path d="M12 20v2"></path>
                <path d="M20.2 6.47l-1.4 1.4"></path>
                <path d="M15.9 5.35l-1.4-1.4"></path>
                <path d="M9 11a3 3 0 1 0 6 0a3 3 0 0 0-6 0"></path>
              </svg>
            </span>
            <span class="icon" v-else>
              <svg
                width="24"
                height="24"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.5"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                <polyline points="14 2 14 8 20 8"></polyline>
                <line x1="16" y1="13" x2="8" y2="13"></line>
                <line x1="16" y1="17" x2="8" y2="17"></line>
                <polyline points="10 9 9 9 8 9"></polyline>
              </svg>
            </span>
            {{ sidebar.title }}
          </div>
          <button class="close-btn" @click="closeSidebar" aria-label="关闭分析面板">×</button>
        </div>
        <div ref="sidebarBody" class="sidebar-body">
          <div v-if="sidebar.type === 'ai'" class="video-evidence">
            <video
              v-if="sidebar.playbackUrl"
              ref="videoPlayer"
              :src="sidebar.playbackUrl"
              controls
              playsinline
              preload="metadata"
              @error="handlePlaybackError"
            ></video>
            <div v-else-if="sidebar.playbackLoading" class="video-evidence-loading">
              正在载入原视频...
            </div>
            <div v-else-if="sidebar.playbackError" class="video-evidence-error" role="alert">
              <span>{{ sidebar.playbackError }}</span>
              <button type="button" @click="retryPlayback">重新加载</button>
            </div>
            <p v-if="sidebar.playbackUrl">点击分析结果中的时间戳，可跳转到对应画面</p>
          </div>
          <div v-if="sidebar.type === 'ai' && sidebar.mode === 'compose'" class="agent-composer">
            <p class="agent-caption">选择分析模式（决定产物形态）</p>
            <div class="goal-presets agent-mode-row">
              <button
                v-for="m in analysisModes"
                :key="m.value"
                :class="{ active: sidebar.analysisMode === m.value }"
                @click="sidebar.analysisMode = m.value"
              >
                <strong>{{ m.title }}</strong>
                <span>{{ m.description }}</span>
              </button>
            </div>
            <p class="agent-caption">告诉 Agent 你希望从视频中得到什么产物</p>
            <p v-if="sidebar.error" class="inline-error" role="alert">{{ sidebar.error }}</p>
            <textarea
              v-model="sidebar.goal"
              aria-label="分析目标"
              maxlength="500"
              placeholder="例如：梳理核心观点，给出带时间戳的证据和可执行建议（Ctrl / ⌘ + Enter 提交）"
              @keydown.ctrl.enter.prevent="submitAgent"
              @keydown.meta.enter.prevent="submitAgent"
            ></textarea>
            <p v-if="sidebar.goal.length > 400" class="field-counter">
              已输入 {{ sidebar.goal.length }} / 500 字
            </p>
            <div class="goal-presets">
              <button
                v-for="preset in goalPresets"
                :key="preset.title"
                :class="{ active: sidebar.goal === preset.prompt }"
                @click="sidebar.goal = preset.prompt"
              >
                <strong>{{ preset.title }}</strong>
                <span>{{ preset.description }}</span>
              </button>
            </div>
            <button class="agent-run-btn" :disabled="!sidebar.goal.trim()" @click="submitAgent">
              {{ sidebar.error ? '重新分析' : '开始分析' }}
            </button>
          </div>

          <div v-else-if="sidebar.loading" class="agent-running">
            <div class="loading-state">
              <div class="quantum-loader small"></div>
              <p aria-live="polite">{{ loadingHeadline }}</p>
              <p v-if="sidebar.streamOffline" class="stream-offline" role="status">
                连接中断，正在自动重连（第 {{ sidebar.streamRetry }} 次）· 任务仍在服务端继续
              </p>
              <p class="loading-hint">可以关闭本面板，任务会在后台继续，完成后会通知你</p>
            </div>
            <div v-if="sidebar.plan?.tasks?.length" class="agent-meta-block">
              <span class="meta-label">任务计划</span>
              <ol>
                <li v-for="task in sidebar.plan.tasks" :key="task">{{ task }}</li>
              </ol>
            </div>
            <div v-if="traceStages.length" class="agent-meta-block">
              <span class="meta-label">已完成阶段</span>
              <div class="stage-list">
                <span v-for="stage in traceStages" :key="stage[0]"
                  >{{ stage[0] }} · {{ stage[1] }}</span
                >
              </div>
            </div>
          </div>

          <div v-else>
            <div v-if="sidebar.type === 'ai'">
              <p v-if="sidebar.error" class="inline-error" role="alert">{{ sidebar.error }}</p>
              <div class="result-actions">
                <button type="button" @click="startNewAnalysis">更换产物</button>
                <button type="button" :disabled="!sidebar.content" @click="copyResult">
                  复制结果
                </button>
                <button type="button" :disabled="!sidebar.content" @click="downloadResult">
                  导出 Markdown
                </button>
              </div>
              <div class="evidence-search">
                <div class="evidence-search-form">
                  <input
                    v-model="sidebar.evidenceQuery"
                    aria-label="视频证据检索"
                    maxlength="500"
                    placeholder="定位 PPT、字幕、代码或某段讲解"
                    @keyup.enter="searchEvidence"
                  />
                  <button
                    type="button"
                    :disabled="sidebar.evidenceLoading || !sidebar.evidenceQuery.trim()"
                    @click="searchEvidence"
                  >
                    {{ sidebar.evidenceLoading ? '检索中' : '定位证据' }}
                  </button>
                </div>
                <p v-if="sidebar.evidenceError" class="evidence-search-error" aria-live="polite">
                  {{ sidebar.evidenceError }}
                </p>
                <div
                  v-if="sidebar.evidenceResults.length"
                  class="evidence-search-results"
                  aria-live="polite"
                >
                  <button
                    v-for="hit in sidebar.evidenceResults"
                    :key="`${hit.startMs}-${hit.endMs}`"
                    type="button"
                    :title="hit.snippet || '该时间段暂无可展示文本'"
                    @click="seekToEvidence(hit.startMs)"
                  >
                    <strong>{{ formatEvidenceTime(hit.startMs) }}</strong>
                    <small>{{ hit.source || '视频证据' }}</small>
                    <span>{{ hit.snippet || '该时间段暂无可展示文本' }}</span>
                  </button>
                </div>
              </div>
              <div class="markdown-content" v-html="renderedMarkdown" @click="seekEvidence"></div>
              <details
                v-if="sidebar.plan?.tasks?.length || traceStages.length"
                class="agent-inspector"
              >
                <summary>分析详情</summary>
                <div class="agent-inspector-content">
                  <div v-if="sidebar.plan?.tasks?.length" class="agent-meta-block">
                    <span class="meta-label">Planner 任务</span>
                    <div v-if="sidebar.editingPlan" class="plan-editor">
                      <div
                        v-for="(_, index) in sidebar.planDraft"
                        :key="index"
                        class="plan-editor-row"
                      >
                        <input
                          v-model="sidebar.planDraft[index]"
                          maxlength="500"
                          :aria-label="`任务 ${index + 1}`"
                        />
                        <button type="button" title="删除任务" @click="removePlanTask(index)">
                          ×
                        </button>
                      </div>
                      <button
                        v-if="sidebar.planDraft.length < 5"
                        type="button"
                        @click="addPlanTask"
                      >
                        添加任务
                      </button>
                      <div class="plan-editor-actions">
                        <button type="button" @click="cancelPlanEdit">取消</button>
                        <button
                          type="button"
                          :disabled="sidebar.rerunLoading"
                          @click="rerunWithPlan"
                        >
                          {{ sidebar.rerunLoading ? '提交中' : '按新计划重跑' }}
                        </button>
                      </div>
                    </div>
                    <template v-else>
                      <ol>
                        <li v-for="task in sidebar.plan.tasks" :key="task">{{ task }}</li>
                      </ol>
                      <button type="button" class="plan-edit-trigger" @click="startPlanEdit">
                        调整计划
                      </button>
                    </template>
                  </div>
                  <div v-if="traceStages.length" class="agent-meta-block">
                    <span class="meta-label">执行轨迹</span>
                    <div class="stage-list">
                      <span v-for="stage in traceStages" :key="stage[0]"
                        >{{ stage[0] }} · {{ stage[1] }}</span
                      >
                    </div>
                  </div>
                  <div
                    v-if="sidebar.evaluation && Object.keys(sidebar.evaluation).length"
                    class="quality-row"
                  >
                    <span
                      >结构完整 {{ sidebar.evaluation.structuredValid ? '通过' : '待完善' }}</span
                    >
                    <span
                      >证据支持 {{ formatPercent(sidebar.evaluation.evidenceSupportRate) }}</span
                    >
                    <span
                      >Critic {{ sidebar.evaluation.criticPassed ? '通过' : '达到轮次上限' }}</span
                    >
                  </div>
                </div>
              </details>
              <div class="follow-up-box">
                <textarea
                  v-model="sidebar.followUp"
                  aria-label="基于视频继续追问"
                  maxlength="500"
                  placeholder="基于视频继续追问...（Ctrl / ⌘ + Enter 发送）"
                  @keydown.ctrl.enter.prevent="submitFollowUp"
                  @keydown.meta.enter.prevent="submitFollowUp"
                ></textarea>
                <button
                  :disabled="sidebar.followUpLoading || !sidebar.followUp.trim()"
                  @click="submitFollowUp"
                >
                  {{ sidebar.followUpLoading ? '分析中' : '追问' }}
                </button>
              </div>
              <div class="feedback-row">
                <span>这个结果有帮助吗？</span>
                <button
                  :disabled="sidebar.feedbackLoading"
                  :class="{ active: sidebar.feedback === 1 }"
                  :aria-pressed="sidebar.feedback === 1"
                  @click="sendFeedback(1)"
                  title="有帮助"
                >
                  赞
                </button>
                <button
                  :disabled="sidebar.feedbackLoading"
                  :class="{ active: sidebar.feedback === -1 }"
                  :aria-pressed="sidebar.feedback === -1"
                  @click="sendFeedback(-1)"
                  title="需改进"
                >
                  踩
                </button>
              </div>
            </div>
            <div v-else class="text-content">
              <p v-if="sidebar.error" class="inline-error" role="alert">{{ sidebar.error }}</p>
              <template v-if="sidebar.content">
                <div class="result-actions">
                  <button type="button" @click="copyResult">复制全文</button>
                  <button type="button" @click="downloadResult">导出文本</button>
                </div>
                <p class="text-meta">{{ transcriptMeta }}</p>
                <pre>{{ sidebar.content }}</pre>
              </template>
              <p v-else-if="!sidebar.error" class="text-meta">这个视频还没有可展示的转写文本。</p>
            </div>
          </div>
        </div>
      </div>

      <div v-if="showAuthModal" class="auth-backdrop" @click.self="closeAuthModal">
        <div
          ref="authPanel"
          class="auth-panel"
          role="dialog"
          aria-modal="true"
          aria-labelledby="auth-title"
          @keydown="trapAuthFocus"
        >
          <div class="auth-header">
            <h2 id="auth-title" class="auth-title">
              {{ authMode === 'login' ? '用户登录' : '新用户注册' }}
            </h2>
            <button class="close-btn" @click="closeAuthModal" aria-label="关闭登录窗口">×</button>
          </div>
          <form class="auth-body" @submit.prevent="handleAuth">
            <div class="input-group">
              <label for="auth-username">用户名</label>
              <input
                id="auth-username"
                v-model="authForm.username"
                type="text"
                placeholder="输入账号"
                autocomplete="username"
                autofocus
              />
            </div>
            <div class="input-group">
              <label for="auth-password">密码</label>
              <input
                id="auth-password"
                v-model="authForm.password"
                type="password"
                placeholder="输入密码"
                :autocomplete="authMode === 'login' ? 'current-password' : 'new-password'"
              />
            </div>
            <div class="input-group" v-if="authMode === 'register'">
              <label for="auth-nickname">昵称</label>
              <input
                id="auth-nickname"
                v-model="authForm.nickname"
                type="text"
                placeholder="设置一个好听的名字"
                autocomplete="nickname"
              />
            </div>
            <div class="auth-action">
              <button type="submit" class="cyber-btn" :disabled="authLoading">
                <span v-if="!authLoading">{{
                  authMode === 'login' ? '立即登录' : '提交注册'
                }}</span>
                <span v-else>请求处理中...</span>
              </button>
            </div>
            <div class="auth-toggle">
              <span class="toggle-text">{{
                authMode === 'login' ? '没有账号?' : '已有账号?'
              }}</span>
              <button
                type="button"
                class="toggle-link"
                :disabled="authLoading"
                @click="switchAuthMode()"
              >
                {{ authMode === 'login' ? '去注册' : '去登录' }}
              </button>
            </div>
            <p
              v-if="authMessage"
              class="auth-msg"
              :class="{ error: authError }"
              :role="authError ? 'alert' : 'status'"
              aria-live="polite"
            >
              {{ authMessage }}
            </p>
          </form>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed, nextTick, ref, watch, onMounted, onUnmounted } from 'vue'
import { apiRequest, captureAuthSession, clearAuthToken, hasAuthToken, setAuthToken } from './api'
import {
  forgetUploadProgress,
  formatBytes,
  formatDurationText,
  hasUploadProgress,
  uploadVideoInChunks,
  validateVideoFile,
} from './chunkUpload'
import { DEMO_ITEM } from './demoData'
import { createTaskStreams } from './taskEvents'
import { useAnalysisWorkspace } from './useAnalysisWorkspace'
import MediaCard from './components/MediaCard.vue'

// --- 变量定义 ---
const DEMO_MODE = new URLSearchParams(window.location.search).has('demo')
const MESSAGE_TIMEOUT_MS = 4000
const file = ref(null)
const videoUrl = ref('')
const message = ref('')
const messageIsError = ref(false)
const uploading = ref(false)
const uploadProgress = ref({
  label: '准备上传',
  filename: '',
  percent: null,
  detail: '',
  warning: '',
})
const uploadAbort = ref(null)
const resumableFile = ref(null)
const resumableChunks = ref({ done: 0, total: 0 })
const list = ref([])
const listLoading = ref(false)
const listError = ref('')
let listRequestVersion = 0
let uploadRequestVersion = 0
let authRequestVersion = 0
const searchQuery = ref('')
const videoPlayer = ref(null)
const sidebarPanel = ref(null)
const sidebarBody = ref(null)
const authPanel = ref(null)
const deletingId = ref(null)
const isOffline = ref(typeof navigator !== 'undefined' && navigator.onLine === false)
const activeTasks = ref([])
const elapsedSeconds = ref(0)
const visibleList = computed(() => {
  const query = searchQuery.value.trim().toLocaleLowerCase()
  if (!query) return list.value
  return list.value.filter((item) => item.filename?.toLocaleLowerCase().includes(query))
})
const isDragOver = ref(false)
const currentUser = ref(null)
const showAuthModal = ref(false)
const authMode = ref('login')
const authLoading = ref(false)
const authMessage = ref('')
const authError = ref(false)
const authForm = ref({ username: '', password: '', nickname: '' })
const taskStreams = createTaskStreams({
  onActiveChange: (tasks) => {
    activeTasks.value = tasks
  },
})
let dragDepth = 0
let messageTimer = null
let elapsedTimer = null
let lastUploadProgress = {}
let focusBeforeAuth = null
let focusBeforeSidebar = null

// --- 状态展示 ---
const activeTaskByMedia = computed(() => {
  const tasks = new Map()
  for (const task of activeTasks.value) {
    const key = String(task.id)
    if (!tasks.has(key)) tasks.set(key, task)
  }
  return tasks
})

const systemStatusText = computed(() => {
  if (isOffline.value) return '网络已断开'
  if (uploading.value) {
    return uploadProgress.value.percent !== null
      ? `上传 ${uploadProgress.value.percent}%`
      : '处理中'
  }
  if (activeTasks.value.length) return `后台任务 ${activeTasks.value.length}`
  return '系统就绪'
})

const elapsedLabel = computed(() => {
  const total = elapsedSeconds.value
  if (total < 1) return ''
  const minutes = String(Math.floor(total / 60)).padStart(2, '0')
  return `${minutes}:${String(total % 60).padStart(2, '0')}`
})

const loadingHeadline = computed(() => {
  const fallback = sidebar.value.type === 'ai' ? 'Agent 正在分析视频证据' : '正在识别视频语音'
  const headline = sidebar.value.statusMessage || fallback
  // 用“已等待”而不是“已运行”：接管历史任务时计时是从打开面板算起的。
  return elapsedLabel.value ? `${headline} · 已等待 ${elapsedLabel.value}` : headline
})

const transcriptMeta = computed(() => {
  const length = sidebar.value.content?.length || 0
  if (!length) return ''
  return `共 ${length.toLocaleString('zh-CN')} 字`
})

const resumeHint = computed(() => {
  const target = resumableFile.value
  if (!target) return ''
  const { done, total } = resumableChunks.value
  const progress = total ? `已完成 ${Math.round((done / total) * 100)}%` : '已保留上传进度'
  return `${target.name} ${progress}，可继续未完成的上传`
})

// --- 核心业务逻辑 ---

const handleDragEnter = () => {
  dragDepth += 1
  isDragOver.value = true
}

// 拖过子元素也会触发 dragleave，用进出计数避免提示文案反复闪烁。
const handleDragLeave = () => {
  dragDepth = Math.max(0, dragDepth - 1)
  if (!dragDepth) isDragOver.value = false
}

const resetDragState = () => {
  dragDepth = 0
  isDragOver.value = false
}

/** 统一入口：登录、格式、体积三道校验全部在进入上传态之前完成。 */
const startUpload = async (selectedFile, extraFileCount = 0) => {
  if (uploading.value) {
    showMsg('已有上传任务在进行，请等当前任务结束', true)
    return
  }
  if (!currentUser.value) {
    showMsg('⚠️ 权限受限：请先登录系统', true)
    openAuthModal()
    return
  }
  if (!selectedFile) return
  const invalid = validateVideoFile(selectedFile)
  if (invalid) {
    showMsg(`⚠️ ${invalid}`, true)
    return
  }
  if (extraFileCount > 0) {
    showMsg(`一次只处理一个视频，已选择 ${selectedFile.name}，其余 ${extraFileCount} 个已忽略`)
  }
  file.value = selectedFile
  videoUrl.value = ''
  await uploadFile()
}

const handleFileChange = async (e) => {
  const selected = e.target.files
  await startUpload(selected?.[0], Math.max(0, (selected?.length || 0) - 1))
  e.target.value = ''
}

const handleDrop = async (e) => {
  resetDragState()
  const dropped = e.dataTransfer?.files
  if (!dropped?.length) return
  await startUpload(dropped[0], dropped.length - 1)
}

const buildUploadWarning = (progress) => {
  if (progress.retryingCount) {
    return `网络不稳定，正在重试 ${progress.retryingCount} 个分片（第 ${progress.retryAttempt}/${progress.retryMaxAttempts} 次）`
  }
  if (progress.resumedChunks) {
    return `已续传：跳过 ${progress.resumedChunks} 个此前完成的分片`
  }
  return ''
}

const applyUploadProgress = (progress) => {
  lastUploadProgress = progress
  const merging = progress.phase === 'merging'
  const detail = [`${formatBytes(progress.uploadedBytes)} / ${formatBytes(progress.totalBytes)}`]
  detail.push(`分片 ${progress.completedChunks}/${progress.totalChunks}`)
  if (!merging && progress.bytesPerSecond) {
    detail.push(`${formatBytes(progress.bytesPerSecond)}/s`)
    const eta = formatDurationText(progress.etaSeconds)
    if (eta) detail.push(`剩余约 ${eta}`)
  }
  uploadProgress.value = {
    label: merging ? '分片已全部送达，正在服务端合并' : '正在安全上传',
    filename: file.value?.name || uploadProgress.value.filename,
    percent: progress.percent,
    detail: detail.join(' · '),
    warning: buildUploadWarning(progress),
  }
}

const rememberResumableUpload = (target) => {
  if (!target || !hasUploadProgress(target, currentUser.value?.id)) {
    resumableFile.value = null
    return
  }
  resumableFile.value = target
  resumableChunks.value = {
    done: lastUploadProgress.completedChunks || 0,
    total: lastUploadProgress.totalChunks || 0,
  }
}

const uploadFile = async () => {
  const target = file.value
  if (!target) return
  if (DEMO_MODE) {
    showMsg('演示模式：已模拟完成分片上传')
    return
  }

  const controller = new AbortController()
  const requestVersion = ++uploadRequestVersion
  const isCurrentSession = captureAuthSession()
  const isCurrentUpload = () => requestVersion === uploadRequestVersion && isCurrentSession()
  uploadAbort.value = controller
  uploading.value = true
  resumableFile.value = null
  lastUploadProgress = {}
  const uploadUserId = currentUser.value?.id
  uploadProgress.value = {
    label: hasUploadProgress(target, uploadUserId) ? '正在核对已上传分片' : '准备分片上传',
    filename: target.name,
    percent: 0,
    detail: `0 B / ${formatBytes(target.size)}`,
    warning: '',
  }

  try {
    const uploadedMedia = await uploadVideoInChunks(
      target,
      (progress) => {
        if (isCurrentUpload()) applyUploadProgress(progress)
      },
      controller.signal,
      uploadUserId,
    )
    if (!isCurrentUpload()) return
    resumableFile.value = null
    showMsg(`✅ ${target.name} 上传完成`)
    await fetchList({ notify: true })
    if (!isCurrentUpload()) return
    openAgent(uploadedMedia)
  } catch (error) {
    if (!isCurrentUpload()) return
    rememberResumableUpload(target)
    if (error?.aborted) {
      showMsg('上传已取消，进度已保留，可点“继续上传”接着传')
      return
    }
    console.error(error)
    showMsg(
      resumableFile.value
        ? `❌ 上传中断：${error.message}（进度已保留，可继续上传）`
        : `❌ 上传失败：${error.message}`,
      true,
    )
  } finally {
    if (isCurrentUpload()) {
      uploading.value = false
      uploadAbort.value = null
      file.value = null
    }
  }
}

const cancelUpload = () => {
  if (!uploadAbort.value) return
  uploadProgress.value = { ...uploadProgress.value, label: '正在取消上传', warning: '' }
  uploadAbort.value.abort()
}

const resumeUpload = async () => {
  const target = resumableFile.value
  if (!target || uploading.value) return
  file.value = target
  await uploadFile()
}

const discardResumableUpload = () => {
  forgetUploadProgress(resumableFile.value, currentUser.value?.id)
  resumableFile.value = null
  resumableChunks.value = { done: 0, total: 0 }
  showMsg('已清除保留的上传进度，下次将从头开始')
}

const handleUrlUpload = async () => {
  const normalizedUrl = videoUrl.value.trim()
  if (!normalizedUrl) return
  if (uploading.value) {
    showMsg('已有上传任务在进行，请等当前任务结束', true)
    return
  }
  if (DEMO_MODE) {
    videoUrl.value = ''
    showMsg('演示模式：已模拟完成链接解析')
    return
  }

  if (!currentUser.value) {
    showMsg('⚠️ 权限受限：请先登录系统', true)
    openAuthModal()
    return
  }

  let parsedUrl
  try {
    parsedUrl = new URL(normalizedUrl)
  } catch {
    parsedUrl = null
  }
  if (!parsedUrl || !['http:', 'https:'].includes(parsedUrl.protocol)) {
    showMsg('⚠️ 请输入合法的 http/https 链接', true)
    return
  }

  uploading.value = true
  const requestVersion = ++uploadRequestVersion
  const isCurrentSession = captureAuthSession()
  const isCurrentUpload = () => requestVersion === uploadRequestVersion && isCurrentSession()
  uploadProgress.value = {
    label: '正在解析视频链接',
    filename: parsedUrl.hostname,
    percent: null,
    detail: '服务端正在拉取源视频，时长取决于源站速度',
    warning: '',
  }
  messageIsError.value = false
  message.value = '正在解析链接并极速下载 (低码率模式)...'

  const formData = new FormData()
  formData.append('url', normalizedUrl)

  try {
    const res = await apiRequest('/media/upload-url', {
      method: 'POST',
      body: formData,
    })
    if (!res.ok) throw new Error(await res.text())
    const uploadedMedia = await res.json()
    if (!isCurrentUpload()) return

    showMsg('✅ 链接资源已入库')
    videoUrl.value = ''
    await fetchList({ notify: true })
    if (!isCurrentUpload()) return
    openAgent(uploadedMedia)
  } catch (error) {
    console.error(error)
    if (!isCurrentUpload()) return
    let errMsg = error.message
    if (errMsg.includes('Unsupported URL')) errMsg = '不支持该平台链接'
    showMsg('❌ 解析失败: ' + errMsg, true)
  } finally {
    if (isCurrentUpload()) uploading.value = false
  }
}

/** 成功提示自动消失；错误提示保留到用户点掉，避免关键失败原因 4 秒后就没了。 */
const showMsg = (msg, isError = false) => {
  clearTimeout(messageTimer)
  messageTimer = null
  message.value = msg
  messageIsError.value = isError
  if (isError) return
  messageTimer = setTimeout(() => {
    if (message.value !== msg) return
    message.value = ''
    messageIsError.value = false
  }, MESSAGE_TIMEOUT_MS)
}

const dismissMessage = () => {
  if (!messageIsError.value) return
  clearTimeout(messageTimer)
  messageTimer = null
  message.value = ''
  messageIsError.value = false
}

const fetchList = async ({ notify = false } = {}) => {
  const requestVersion = ++listRequestVersion
  const isCurrentSession = captureAuthSession()
  const isCurrentRequest = () => requestVersion === listRequestVersion && isCurrentSession()
  if (DEMO_MODE) return list.value
  if (!currentUser.value) {
    list.value = []
    return list.value
  }
  listLoading.value = true
  listError.value = ''
  try {
    // 带时间戳绕开浏览器缓存，避免删除/新增之后列表还是旧的。
    const res = await apiRequest(`/media/list?_t=${Date.now()}`)
    if (res.status === 401) return null
    if (!res.ok) throw new Error('加载视频列表失败')
    const media = await res.json()
    if (!isCurrentRequest()) return null
    list.value = media
  } catch (error) {
    if (!isCurrentRequest()) return null
    console.error(error)
    listError.value = '视频资料库加载失败，请稍后重试'
    if (notify) showMsg('视频资料库加载失败，请稍后刷新', true)
    return null
  } finally {
    if (isCurrentRequest()) listLoading.value = false
  }
  return list.value
}

const {
  sidebar,
  goalPresets,
  analysisModes,
  traceStages,
  renderedMarkdown,
  transcribe,
  closeSidebar,
  openAgent,
  submitAgent,
  startNewAnalysis,
  showDemoResult,
  startPlanEdit,
  cancelPlanEdit,
  addPlanTask,
  removePlanTask,
  rerunWithPlan,
  submitFollowUp,
  searchEvidence,
  sendFeedback,
  retryPlayback,
  handlePlaybackError,
  resetWorkspace,
  discardMediaWorkspace,
  formatPercent,
} = useAnalysisWorkspace({
  demoMode: DEMO_MODE,
  taskStreams,
  showMessage: showMsg,
  refreshMediaList: fetchList,
  findMediaItem: (id) => list.value.find((item) => item.id === id),
  onAnswerAppended: () => scrollToLatestAnswer(),
})

/** 追问的答案追加在长文末尾，主动滚过去，否则用户会以为“点了没反应”。 */
const scrollToLatestAnswer = async () => {
  await nextTick()
  const container = sidebarBody.value?.querySelector('.markdown-content')
  if (!container) return
  const headings = container.querySelectorAll('h2, h3')
  const anchor = headings.length ? headings[headings.length - 1] : container.lastElementChild
  anchor?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

const seekVideo = (seconds) => {
  if (!Number.isFinite(seconds)) return
  const player = videoPlayer.value
  if (!player) {
    if (sidebar.value.playbackError) {
      showMsg('原视频加载失败，无法跳转，可先点“重新加载”', true)
    } else if (sidebar.value.playbackLoading) {
      showMsg('原视频还在载入，稍等一下再点这个时间戳')
    } else {
      showMsg('这个视频暂时没有可播放的原片，无法跳转', true)
    }
    return
  }
  if (player.readyState === 0) {
    player.addEventListener('loadedmetadata', () => seekVideo(seconds), { once: true })
    return
  }
  const duration = player.duration
  const maxTime = Number.isFinite(duration) ? Math.max(0, duration - 0.1) : Number.MAX_SAFE_INTEGER
  player.currentTime = Math.min(Math.max(0, seconds), maxTime)
  player.play().catch(() => {})
  player.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
}

const seekEvidence = (event) => {
  const link = event.target.closest('a[href^="#video-t="]')
  if (!link) return
  event.preventDefault()
  seekVideo(Number(link.getAttribute('href').split('=')[1]))
}

const seekToEvidence = (timestampMs) => seekVideo(Number(timestampMs) / 1000)
const formatEvidenceTime = (timestampMs) => {
  const seconds = Math.max(0, Math.floor(Number(timestampMs) / 1000))
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  const time = `${String(minutes).padStart(2, '0')}:${String(seconds % 60).padStart(2, '0')}`
  return hours ? `${String(hours).padStart(2, '0')}:${time}` : time
}

/** Clipboard API 在非 HTTPS 环境不可用，这里保留一条降级路径，避免“复制失败”变成死路。 */
const copyToClipboard = async (text) => {
  try {
    await navigator.clipboard.writeText(text)
    return true
  } catch {
    // 继续走下面的降级方案。
  }
  try {
    const scratch = document.createElement('textarea')
    scratch.value = text
    scratch.setAttribute('readonly', '')
    scratch.style.position = 'fixed'
    scratch.style.top = '0'
    scratch.style.opacity = '0'
    document.body.appendChild(scratch)
    scratch.select()
    const copied = document.execCommand('copy')
    document.body.removeChild(scratch)
    return copied
  } catch {
    return false
  }
}

const copyResult = async () => {
  const content = sidebar.value.content
  if (!content) {
    showMsg('还没有可复制的内容', true)
    return
  }
  const label = sidebar.value.type === 'ai' ? '分析结果' : '转写全文'
  if (await copyToClipboard(content)) showMsg(`${label}已复制`)
  else showMsg('复制失败，请手动选中内容后复制', true)
}

const resultFileBaseName = () => {
  const title = sidebar.value.title || ''
  const raw = title.split(' · ').slice(1).join(' · ') || title
  const cleaned = raw
    .replace(/\.[^/.]+$/, '')
    .replace(/[\\/:*?"<>|]/g, '_')
    .trim()
  return cleaned || (sidebar.value.type === 'ai' ? 'analysis' : 'transcript')
}

const downloadResult = () => {
  const content = sidebar.value.content
  if (!content) {
    showMsg('还没有可导出的内容', true)
    return
  }
  const isMarkdown = sidebar.value.type === 'ai'
  const blob = new Blob([content], {
    type: isMarkdown ? 'text/markdown;charset=utf-8' : 'text/plain;charset=utf-8',
  })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `${resultFileBaseName()}.${isMarkdown ? 'md' : 'txt'}`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  // 立刻 revoke 在部分浏览器会导致下载拿不到内容，延后一拍更稳。
  setTimeout(() => URL.revokeObjectURL(url), 0)
  showMsg(`已导出 ${link.download}`)
}

const deleteItem = async (item) => {
  if (DEMO_MODE) {
    list.value = list.value.filter((i) => i.id !== item.id)
    discardMediaWorkspace(item.id)
    showMsg('演示任务已移除')
    return
  }
  if (deletingId.value) return
  const runningTask = activeTaskByMedia.value.get(String(item.id))
  const warning = runningTask
    ? '\n\n注意：该视频还有任务正在后台执行，删除后这次的结果会丢失。'
    : ''
  if (!confirm(`确认要永久删除 "${item.filename}" 吗？${warning}`)) return
  deletingId.value = item.id
  const isCurrentSession = captureAuthSession()
  try {
    const res = await apiRequest(`/media/delete?id=${item.id}`, { method: 'DELETE' })
    const text = await res.text()
    if (!isCurrentSession()) return
    if (res.ok) {
      listRequestVersion += 1
      listLoading.value = false
      showMsg(`已删除 ${item.filename}`)
      list.value = list.value.filter((i) => i.id !== item.id)
      discardMediaWorkspace(item.id)
    } else {
      showMsg('❌ ' + text, true)
    }
  } catch (e) {
    if (!isCurrentSession()) return
    showMsg('❌ 删除请求失败', true)
  } finally {
    if (isCurrentSession()) deletingId.value = null
  }
}

const downloadAudio = async (item) => {
  if (DEMO_MODE) {
    showMsg(`演示模式：${item.filename} 音频已准备`)
    return
  }
  let fileName = item.filename || 'audio.mp3'
  fileName = fileName.replace(/\.[^/.]+$/, '') + '.mp3'
  try {
    showMsg('正在转码并下载...')
    const res = await apiRequest(`/analysis/download?id=${item.id}`)
    // 失败时后端返回的是 JSON 信封，api.js 会把 message 解包给 text()，
    // 这里读出来向上抛，避免把“视频不存在 / 无权访问 / 转码失败”统一显示成同一句话。
    if (!res.ok) throw new Error((await res.text()) || '请稍后重试')
    const blob = await res.blob()
    const downloadUrl = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = downloadUrl
    link.download = fileName
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(downloadUrl)
    showMsg('✅ 下载完成')
  } catch (e) {
    showMsg('音频下载失败：' + (e?.message || '请稍后重试'), true)
  }
}

const restoreFocus = (element) => {
  if (element?.isConnected && typeof element.focus === 'function') element.focus()
}

const openAuthModal = () => {
  if (showAuthModal.value) return
  focusBeforeAuth = document.activeElement
  showAuthModal.value = true
  authMessage.value = ''
  authForm.value = { username: '', password: '', nickname: '' }
}
const closeAuthModal = () => {
  authRequestVersion += 1
  authLoading.value = false
  showAuthModal.value = false
  restoreFocus(focusBeforeAuth)
  focusBeforeAuth = null
}
const closeActiveOverlay = () => {
  if (showAuthModal.value) closeAuthModal()
  else if (sidebar.value.visible) closeSidebar()
}
const handleKeydown = (event) => {
  if (event.key === 'Escape') closeActiveOverlay()
}

/** 弹窗内循环 Tab，键盘用户不会一路跳到被遮住的背景里。 */
const trapAuthFocus = (event) => {
  trapPanelFocus(event, authPanel.value)
}
const trapPanelFocus = (event, panel) => {
  if (event.key !== 'Tab' || !panel) return
  const focusable = [
    ...panel.querySelectorAll(
      'button, input, textarea, select, a[href], summary, [tabindex]:not([tabindex="-1"])',
    ),
  ].filter((element) => !element.disabled && element.offsetParent !== null)
  if (!focusable.length) return
  const first = focusable[0]
  const last = focusable[focusable.length - 1]
  const active = document.activeElement
  if (event.shiftKey && (active === first || active === panel || !panel.contains(active))) {
    event.preventDefault()
    last.focus()
  } else if (!event.shiftKey && active === last) {
    event.preventDefault()
    first.focus()
  }
}

const switchAuthMode = ({ keepMessage = false } = {}) => {
  authMode.value = authMode.value === 'login' ? 'register' : 'login'
  if (!keepMessage) authMessage.value = ''
}
const handleAuth = async () => {
  if (authLoading.value) return
  if (!authForm.value.username || !authForm.value.password) {
    authMessage.value = '请输入完整的账号和密码'
    authError.value = true
    return
  }
  authLoading.value = true
  authMessage.value = ''
  const requestVersion = ++authRequestVersion
  const mode = authMode.value
  const endpoint = mode === 'login' ? '/user/login' : '/user/register'
  try {
    const res = await apiRequest(endpoint, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(authForm.value),
    })
    if (requestVersion !== authRequestVersion) return
    if (!res.ok) {
      const message = await res.text()
      if (requestVersion !== authRequestVersion) return
      authMessage.value = message || `请求失败（HTTP ${res.status}）`
      authError.value = true
      return
    }
    const data = await res.json().catch(() => null)
    if (requestVersion !== authRequestVersion) return
    if (!data?.userInfo) {
      authMessage.value = '服务端返回异常，请稍后重试'
      authError.value = true
      return
    }
    if (mode === 'login') {
      setAuthToken(data.token)
      currentUser.value = data.userInfo
      localStorage.setItem('user', JSON.stringify(data.userInfo))
      closeAuthModal()
      showMsg(`欢迎回来，${data.userInfo.nickname}`)
      fetchList({ notify: true })
    } else {
      authMessage.value = '注册成功，账号密码已保留，直接点“立即登录”即可'
      authError.value = false
      switchAuthMode({ keepMessage: true })
    }
  } catch (e) {
    if (requestVersion !== authRequestVersion) return
    console.error(e)
    authMessage.value = e?.message || '网络连接错误'
    authError.value = true
  } finally {
    if (requestVersion === authRequestVersion) authLoading.value = false
  }
}
/** 退出与登录失效走同一套清理，避免两处漏掉不同的字段。 */
const resetSessionState = () => {
  uploadRequestVersion += 1
  listRequestVersion += 1
  authRequestVersion += 1
  authLoading.value = false
  deletingId.value = null
  listLoading.value = false
  listError.value = ''
  uploadAbort.value?.abort()
  uploadAbort.value = null
  taskStreams.stopAll()
  resetWorkspace()
  currentUser.value = null
  list.value = []
  searchQuery.value = ''
  videoUrl.value = ''
  file.value = null
  resumableFile.value = null
  resumableChunks.value = { done: 0, total: 0 }
  uploading.value = false
  localStorage.removeItem('user')
}

const logout = () => {
  if (hasAuthToken()) {
    apiRequest('/user/logout', { method: 'POST' }).catch(() => {})
  }
  resetSessionState()
  clearAuthToken()
  showMsg('已退出系统')
}

const handleAuthExpired = () => {
  resetSessionState()
  showMsg('登录状态已失效，请重新登录', true)
  openAuthModal()
}

const handleOnline = () => {
  isOffline.value = false
  showMsg('网络已恢复，正在同步最新状态')
  if (currentUser.value) fetchList()
}

const handleOffline = () => {
  isOffline.value = true
  showMsg('网络已断开：上传会自动重试，后台任务会在恢复后继续', true)
}

// 上传中误关标签页会白丢已传分片，这里让浏览器先问一句。
const handleBeforeUnload = (event) => {
  if (!uploading.value) return
  event.preventDefault()
  event.returnValue = ''
}

// 打开弹层时挂上标记类，锁背景滚动的规则只在窄屏生效（见样式里的说明）。
const overlayOpen = computed(() => sidebar.value.visible || showAuthModal.value)
watch(overlayOpen, (open) => {
  document.body.classList.toggle('overlay-open', open)
})

watch(
  () => sidebar.value.visible,
  async (visible) => {
    if (visible) {
      focusBeforeSidebar = document.activeElement
      await nextTick()
      sidebarPanel.value?.focus()
      return
    }
    restoreFocus(focusBeforeSidebar)
    focusBeforeSidebar = null
  },
)

// 长任务给一个时间锚点，用户才不会怀疑是不是卡死了。
watch(
  () => sidebar.value.loading,
  (loading) => {
    clearInterval(elapsedTimer)
    elapsedTimer = null
    elapsedSeconds.value = 0
    if (!loading) return
    const startedAt = Date.now()
    elapsedTimer = setInterval(() => {
      elapsedSeconds.value = Math.floor((Date.now() - startedAt) / 1000)
    }, 1000)
  },
)

onMounted(() => {
  window.addEventListener('auth-expired', handleAuthExpired)
  window.addEventListener('keydown', handleKeydown)
  window.addEventListener('online', handleOnline)
  window.addEventListener('offline', handleOffline)
  window.addEventListener('beforeunload', handleBeforeUnload)
  if (DEMO_MODE) {
    currentUser.value = { id: 1, nickname: 'Agent Demo' }
    list.value = [DEMO_ITEM]
    openAgent(DEMO_ITEM)
    showDemoResult()
    return
  }
  const savedUser = localStorage.getItem('user')
  if (savedUser && hasAuthToken()) {
    try {
      currentUser.value = JSON.parse(savedUser)
    } catch (e) {}
  }
  fetchList({ notify: Boolean(currentUser.value) })
})
onUnmounted(() => {
  uploadRequestVersion += 1
  listRequestVersion += 1
  authRequestVersion += 1
  resetWorkspace()
  window.removeEventListener('auth-expired', handleAuthExpired)
  window.removeEventListener('keydown', handleKeydown)
  window.removeEventListener('online', handleOnline)
  window.removeEventListener('offline', handleOffline)
  window.removeEventListener('beforeunload', handleBeforeUnload)
  clearTimeout(messageTimer)
  clearInterval(elapsedTimer)
  uploadAbort.value?.abort()
  document.body.classList.remove('overlay-open')
  taskStreams.stopAll()
})
</script>

<style>
/* 字体使用系统字体栈（--font-sans / --font-display / --font-mono），不再从网络加载 */

:root {
  /* 设计变量：浅色中性底 + 单一强调色。旧变量名保留，方便逐步替换。 */
  --bg-deep: #f7f7f8; /* 页面底色 */
  --bg-card: #ffffff; /* 卡片、面板 */
  --bg-subtle: #f4f4f5; /* 输入框、代码块、次级区域 */
  --accent-rgb: 79 70 229; /* 强调色 indigo-600 的 RGB，用于半透明 */
  --accent-lime: rgb(var(--accent-rgb)); /* 历史命名：现为唯一强调色 */
  --accent-purple: #7c3aed;
  --text-main: #18181b;
  --text-sub: #71717a;
  --text-inverse: #ffffff; /* 强调色上的文字 */
  --border-tech: #e4e4e7;
  --danger: #e5484d;
  --danger-text: #dc2626;
  --success: #16a34a;
  --shadow-float: 0 1px 2px rgba(15, 23, 42, 0.04), 0 4px 16px rgba(15, 23, 42, 0.06);
  --shadow-glow-lime: 0 0 0 3px rgb(var(--accent-rgb) / 0.12);

  --font-sans:
    'Segoe UI Variable Text', 'Segoe UI', -apple-system, BlinkMacSystemFont, 'PingFang SC',
    'Hiragino Sans GB', 'Microsoft YaHei', system-ui, sans-serif;
  --font-display:
    'Segoe UI Variable Display', 'Segoe UI', -apple-system, BlinkMacSystemFont, 'PingFang SC',
    'Microsoft YaHei', system-ui, sans-serif;
  /* 中文先回退到雅黑，避免 monospace 在中文 Windows 上落到新宋体 */
  --font-mono:
    'Cascadia Mono', 'Cascadia Code', Consolas, 'SF Mono', Menlo, 'Microsoft YaHei', monospace;
}

* {
  box-sizing: border-box;
  margin: 0;
  padding: 0;
}

html,
body,
#app {
  margin: 0 !important;
  padding: 0 !important;
  width: 100vw !important;
  max-width: 100vw !important;
  min-height: 100vh !important;
  overflow-x: hidden;
  background-color: var(--bg-deep);
}

.app-stage {
  position: relative;
  z-index: 1;
  width: 100%;
  min-height: 100vh;
  color: var(--text-main);
  font-family: var(--font-sans);
}

.ambient-noise {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  display: none;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 200 200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='noiseFilter'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.65' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23noiseFilter)' opacity='0.05'/%3E%3C/svg%3E");
  pointer-events: none;
  z-index: -1;
}
.ambient-glow {
  position: fixed;
  top: -20%;
  left: 20%;
  width: 60vw;
  height: 60vh;
  background: radial-gradient(circle, rgb(var(--accent-rgb) / 0.05) 0%, rgba(255, 255, 255, 0) 70%);
  pointer-events: none;
  z-index: -2;
}

/* 导航 */
.navbar {
  position: sticky;
  top: 0;
  z-index: 100;
  width: 100%;
  padding: 1.2rem 0;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--border-tech);
}
.nav-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 2rem;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.brand {
  display: flex;
  align-items: baseline;
  gap: 2px;
}
.brand-do {
  font-family: var(--font-display);
  font-size: 1.5rem;
  font-weight: 700;
  color: var(--text-main);
  letter-spacing: -0.04em;
}
.brand-video {
  font-family: var(--font-display);
  font-size: 1.5rem;
  font-weight: 400;
  letter-spacing: -0.02em;
}
.beta-badge {
  font-size: 0.65rem;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--accent-lime);
  background: rgb(var(--accent-rgb) / 0.08);
  border: 1px solid rgb(var(--accent-rgb) / 0.2);
  padding: 1px 7px;
  border-radius: 999px;
  margin-left: 8px;
  transform: translateY(-4px);
}

.nav-controls {
  display: flex;
  align-items: center;
  gap: 15px;
}
.auth-btn {
  background: transparent;
  border: 1px solid var(--border-tech);
  color: var(--accent-lime);
  padding: 6px 16px;
  border-radius: 4px;
  font-family: var(--font-sans);
  font-weight: 600;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.2s;
  font-size: 0.85rem;
}
.auth-btn:hover {
  background: rgb(var(--accent-rgb) / 0.1);
  border-color: var(--accent-lime);
  box-shadow: none;
}
.user-profile {
  display: flex;
  align-items: center;
  gap: 10px;
  font-family: var(--font-sans);
  font-size: 0.9rem;
  color: var(--text-main);
}
.user-name {
  color: var(--text-main);
  font-weight: 500;
}
.logout-btn {
  background: none;
  border: none;
  color: var(--text-sub);
  cursor: pointer;
  padding: 4px;
  display: flex;
  align-items: center;
  transition: color 0.3s;
}
.logout-btn:hover {
  color: var(--danger);
}

.status-pill {
  display: flex;
  align-items: center;
  gap: 8px;
  background: var(--bg-card);
  padding: 6px 12px;
  border-radius: 4px;
  border: 1px solid var(--border-tech);
  font-size: 0.8rem;
  color: var(--text-sub);
}
.status-dot {
  width: 6px;
  height: 6px;
  background: var(--success);
  border-radius: 50%;
}
.status-pill.is-active .status-dot {
  animation: pulse-lime 1.5s infinite alternate;
}

/* Hero */
.main-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 4rem 2rem;
}
.hero-section {
  text-align: center;
  margin-bottom: 4.5rem;
  animation: slideUpFade 0.8s forwards;
}
.slogan-main {
  font-family: var(--font-display);
  font-size: clamp(2.25rem, 5vw, 3.5rem);
  font-weight: 700;
  line-height: 1.1;
  letter-spacing: -0.035em;
  color: var(--text-main);
  margin-bottom: 0.75rem;
}
.slogan-sub {
  font-size: 1rem;
  color: var(--text-sub);
  margin-bottom: 2.5rem;
}

/* 上传区：两张并排的卡片（本地文件 / 视频链接） */
.upload-wrapper {
  max-width: 820px;
  margin: 0 auto;
  opacity: 0;
  animation: slideUpFade 0.6s 0.1s forwards;
}

.upload-magnet {
  position: relative;
  border-radius: 12px;
}
.upload-magnet.processing {
  height: 260px;
  background: var(--bg-card);
  border: 1px solid var(--border-tech);
  box-shadow: var(--shadow-float);
  overflow: hidden;
}

.split-container {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.skew-pane {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 240px;
  padding: 32px 24px;
  background: var(--bg-card);
  border: 1px solid var(--border-tech);
  border-radius: 12px;
  box-shadow: var(--shadow-float);
  cursor: pointer;
  transition:
    border-color 0.2s,
    box-shadow 0.2s,
    transform 0.2s;
}
.skew-pane:hover {
  border-color: rgb(var(--accent-rgb) / 0.45);
  box-shadow: var(--shadow-float), var(--shadow-glow-lime);
  transform: translateY(-2px);
}
.pane-local {
  border-style: dashed;
  border-color: #d4d4d8;
}
.upload-magnet.is-dragover .pane-local {
  border-color: var(--accent-lime);
  background: rgb(var(--accent-rgb) / 0.04);
}
.pane-url {
  cursor: default;
}
.split-gap {
  display: none;
}

.pane-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 100%;
  text-align: center;
}

.magnet-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  margin-bottom: 16px;
  border-radius: 12px;
  color: var(--accent-lime);
  background: rgb(var(--accent-rgb) / 0.08);
}
.magnet-icon svg {
  width: 24px;
  height: 24px;
}
.magnet-title {
  margin-bottom: 4px;
  font-family: var(--font-display);
  font-size: 1.125rem;
  font-weight: 600;
  letter-spacing: -0.01em;
  color: var(--text-main);
}
.magnet-desc {
  font-size: 0.85rem;
  color: var(--text-sub);
}

.url-input-box {
  display: flex;
  align-items: center;
  width: 100%;
  max-width: 300px;
  margin-top: 18px;
  padding: 2px 4px 2px 12px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-tech);
  border-radius: 8px;
  transition:
    border-color 0.2s,
    box-shadow 0.2s,
    background 0.2s;
}
.url-input-box:focus-within {
  background: var(--bg-card);
  border-color: rgb(var(--accent-rgb) / 0.6);
  box-shadow: var(--shadow-glow-lime);
}
.url-input-box input {
  flex: 1;
  min-width: 0;
  padding: 8px 0;
  background: transparent;
  border: none;
  outline: none;
  color: var(--text-main);
  font-family: var(--font-sans);
  font-size: 0.875rem;
}
.url-input-box input:focus-visible {
  outline: none;
}
.url-input-box input::placeholder {
  color: #a1a1aa;
}
.url-go-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 6px;
  background: var(--accent-lime);
  color: var(--text-inverse);
  cursor: pointer;
  transition: background 0.2s;
}
.url-go-btn:hover {
  background: #4338ca;
}

/* 处理中状态 */
.magnet-content.busy {
  height: 100%;
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: var(--bg-card);
  position: relative;
  z-index: 50;
}
.busy-text {
  margin-top: 15px;
  color: var(--accent-lime);
  font-family: var(--font-mono);
  animation: pulse-lime 2s infinite;
}
.busy-file {
  max-width: 80%;
  margin-top: 8px;
  color: var(--text-sub);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.upload-progress {
  width: min(320px, 72%);
  height: 4px;
  margin-top: 20px;
  background: var(--border-tech);
  overflow: hidden;
}
.upload-progress span {
  display: block;
  height: 100%;
  background: var(--accent-lime);
  transition: width 0.25s ease;
}
.busy-stat {
  max-width: 82%;
  margin-top: 10px;
  color: var(--text-sub);
  font-family: var(--font-mono);
  font-size: 0.78rem;
  text-align: center;
}
.busy-warning {
  max-width: 82%;
  margin-top: 8px;
  color: var(--danger-text);
  font-family: var(--font-mono);
  font-size: 0.78rem;
  text-align: center;
}
.busy-actions {
  margin-top: 16px;
}
.busy-actions button {
  border: 1px solid var(--border-tech);
  border-radius: 4px;
  background: transparent;
  color: var(--text-sub);
  padding: 7px 14px;
  font-size: 0.8rem;
  cursor: pointer;
  transition: all 0.3s;
}
.busy-actions button:hover {
  border-color: var(--danger);
  color: var(--danger-text);
}
/* === [END] 重构结束 === */

.upload-resume {
  margin-top: 16px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 12px 16px;
  background: var(--bg-card);
  border: 1px solid var(--border-tech);
  border-left: 2px solid var(--accent-lime);
  color: var(--text-sub);
  font-size: 0.85rem;
  text-align: left;
}
.upload-resume button {
  border: 1px solid var(--border-tech);
  border-radius: 4px;
  background: transparent;
  color: var(--accent-lime);
  padding: 6px 12px;
  cursor: pointer;
}
.upload-resume button:hover {
  border-color: var(--accent-lime);
  background: rgb(var(--accent-rgb) / 0.08);
}

.notification-bar {
  display: inline-block;
  margin-top: 2rem;
  padding: 10px 18px;
  border: 1px solid rgb(var(--accent-rgb) / 0.2);
  border-radius: 8px;
  background: rgb(var(--accent-rgb) / 0.08);
  color: var(--accent-lime);
  font-size: 0.9rem;
  font-weight: 500;
}
.notification-bar.error {
  border-color: #fecaca;
  background: #fef2f2;
  color: var(--danger-text);
  cursor: pointer;
}

.quantum-loader {
  width: 50px;
  height: 50px;
  border: 3px solid var(--border-tech);
  border-top-color: var(--accent-lime);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin-bottom: 1rem;
  box-shadow: none;
}
.quantum-loader.small {
  width: 30px;
  height: 30px;
  margin: 0 auto;
}

/* Workspace */
.workspace-section {
  opacity: 0;
  animation: slideUpFade 0.8s 0.4s forwards;
}
.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 1.25rem;
}
.library-title {
  display: flex;
  align-items: center;
  gap: 12px;
}
.section-header h3 {
  font-size: 1.25rem;
  font-weight: 600;
  letter-spacing: -0.01em;
}
.count-chip {
  padding: 2px 9px;
  border-radius: 999px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-tech);
  color: var(--text-sub);
  font-size: 0.75rem;
  font-variant-numeric: tabular-nums;
}
.library-search {
  width: min(320px, 42vw);
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 8px 12px;
  border: 1px solid var(--border-tech);
  border-radius: 8px;
  background: var(--bg-card);
  color: var(--text-sub);
  transition:
    border-color 0.2s,
    box-shadow 0.2s;
}
.library-search:focus-within {
  border-color: rgb(var(--accent-rgb) / 0.6);
  box-shadow: var(--shadow-glow-lime);
  color: var(--accent-lime);
}
.library-search input:focus-visible {
  outline: none;
}
.library-search input {
  width: 100%;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--text-main);
  font: inherit;
}
.library-empty {
  padding: 52px 20px;
  text-align: center;
  color: var(--text-sub);
  border: 1px dashed #d4d4d8;
  border-radius: 12px;
}
.library-empty button {
  margin-top: 12px;
  border: 0;
  background: transparent;
  color: var(--accent-lime);
  cursor: pointer;
}
.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
}

/* Sidebar */
.sidebar-backdrop {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(15, 23, 42, 0.3);
  backdrop-filter: blur(3px);
  z-index: 998;
}
.sidebar-panel {
  position: fixed;
  top: 0;
  right: -920px;
  width: 880px;
  max-width: calc(100vw - 24px);
  height: 100%;
  background: var(--bg-card);
  border-left: 1px solid var(--border-tech);
  z-index: 999;
  transition: right 0.4s cubic-bezier(0.19, 1, 0.22, 1);
  display: flex;
  flex-direction: column;
  box-shadow: -16px 0 40px rgba(15, 23, 42, 0.08);
}
.sidebar-panel.is-open {
  right: 0;
}
.sidebar-header {
  padding: 16px 28px;
  border-bottom: 1px solid var(--border-tech);
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: var(--bg-card);
}
.sidebar-title {
  min-width: 0;
  font-family: var(--font-display);
  font-size: 1.05rem;
  font-weight: 600;
  letter-spacing: -0.01em;
  color: var(--text-main);
  display: flex;
  align-items: center;
  gap: 10px;
}
.icon {
  color: var(--accent-lime);
  display: flex;
  align-items: center;
}
.close-btn {
  flex: none;
  width: 36px;
  height: 36px;
  background: none;
  border: none;
  border-radius: 8px;
  color: var(--text-sub);
  cursor: pointer;
  transition:
    color 0.2s,
    background 0.2s;
  font-size: 1.25rem;
}
.close-btn:hover {
  color: var(--text-main);
  background: var(--bg-subtle);
}
.sidebar-body {
  flex: 1;
  overflow-y: auto;
  padding: 28px;
}
.loading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: var(--text-sub);
  gap: 20px;
}
.markdown-content,
.text-content {
  line-height: 1.75;
  color: var(--text-main);
  font-size: 0.95rem;
}
.text-content pre {
  white-space: pre-wrap;
  font-family: var(--font-mono);
  font-size: 0.85rem;
  background: var(--bg-subtle);
  padding: 16px;
  border-radius: 10px;
  border: 1px solid var(--border-tech);
  color: var(--text-main);
}
.text-meta {
  margin-bottom: 10px;
  color: var(--text-sub);
  font-size: 0.8rem;
}
.markdown-content h1,
.markdown-content h2,
.markdown-content h3 {
  color: var(--text-main);
  margin-top: 1.6em;
  margin-bottom: 0.6em;
  font-family: var(--font-display);
  letter-spacing: -0.01em;
  line-height: 1.35;
}
.markdown-content h1 {
  margin-top: 0.4em;
  font-size: 1.35rem;
  font-weight: 700;
  border-bottom: 1px solid var(--border-tech);
  padding-bottom: 12px;
}
.markdown-content h2 {
  font-size: 1.1rem;
  font-weight: 600;
}
.markdown-content h3 {
  font-size: 1rem;
  font-weight: 600;
}
/* 结果里的第一个二级标题当作文档标题，拉开层级 */
.markdown-content h2:first-of-type {
  margin-top: 0.4em;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-tech);
  font-size: 1.35rem;
  font-weight: 700;
}
.markdown-content ul {
  padding-left: 20px;
}
.markdown-content li {
  margin-bottom: 8px;
  color: var(--text-main);
}
.markdown-content li::marker {
  color: var(--text-sub);
}
.markdown-content strong {
  color: var(--text-main);
  font-weight: 600;
}
.markdown-content p {
  margin-bottom: 1em;
}
.markdown-content blockquote {
  margin: 0 0 1em;
  padding: 10px 14px;
  border-radius: 8px;
  background: var(--bg-subtle);
  color: var(--text-sub);
}
.markdown-content a[href^='#video-t='] {
  display: inline-block;
  padding: 1px 7px;
  border-radius: 6px;
  background: rgb(var(--accent-rgb) / 0.08);
  color: var(--accent-lime);
  text-decoration: none;
  font-family: var(--font-mono);
  font-size: 0.82rem;
  font-variant-numeric: tabular-nums;
  transition:
    background 0.2s,
    color 0.2s;
}
.markdown-content a[href^='#video-t=']:hover {
  background: var(--accent-lime);
  color: var(--text-inverse);
}
.result-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-bottom: 18px;
}
.result-actions button {
  border: 1px solid var(--border-tech);
  border-radius: 8px;
  background: var(--bg-card);
  color: var(--text-main);
  font-size: 0.85rem;
  padding: 7px 12px;
  cursor: pointer;
  transition:
    background 0.2s,
    border-color 0.2s;
}
.result-actions button:hover:not(:disabled) {
  background: var(--bg-subtle);
  border-color: #d4d4d8;
}
.result-actions button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

/* Agent workspace */
.video-evidence {
  margin: -28px -28px 24px;
  background: #0b0b0f;
  border-bottom: 1px solid var(--border-tech);
}
.video-evidence video {
  display: block;
  width: 100%;
  max-height: 420px;
  aspect-ratio: 16 / 9;
  background: #0b0b0f;
  object-fit: contain;
}
.video-evidence p,
.video-evidence-loading {
  padding: 10px 28px;
  background: var(--bg-subtle);
  color: var(--text-sub);
  font-size: 0.8rem;
}
.video-evidence-loading {
  min-height: 110px;
  display: grid;
  place-items: center;
}
.video-evidence-error {
  min-height: 110px;
  padding: 18px 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  background: #fef2f2;
  color: var(--danger-text);
}
.video-evidence-error button {
  border: 1px solid #fecaca;
  background: var(--bg-card);
  color: var(--danger-text);
  padding: 6px 12px;
  border-radius: 8px;
  cursor: pointer;
}
.agent-composer {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.agent-caption {
  margin-top: 6px;
  color: var(--text-main);
  font-size: 0.9rem;
  font-weight: 600;
  line-height: 1.5;
}
.inline-error {
  padding: 10px 14px;
  border: 1px solid #fecaca;
  border-radius: 8px;
  background: #fef2f2;
  color: var(--danger-text);
  font-size: 0.9rem;
  line-height: 1.5;
}
.agent-composer textarea,
.follow-up-box textarea {
  width: 100%;
  min-height: 130px;
  resize: vertical;
  background: var(--bg-card);
  color: var(--text-main);
  border: 1px solid var(--border-tech);
  border-radius: 10px;
  padding: 12px 14px;
  font-family: var(--font-sans);
  font-size: 0.92rem;
  line-height: 1.6;
  outline: none;
  transition:
    border-color 0.2s,
    box-shadow 0.2s;
}
.agent-composer textarea:focus,
.follow-up-box textarea:focus {
  border-color: rgb(var(--accent-rgb) / 0.6);
  box-shadow: var(--shadow-glow-lime);
}
.agent-composer textarea:focus-visible,
.follow-up-box textarea:focus-visible {
  outline: none;
}
.field-counter {
  margin-top: -6px;
  color: var(--text-sub);
  font-size: 0.76rem;
  font-variant-numeric: tabular-nums;
  text-align: right;
}
.goal-presets {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}
.goal-presets button,
.feedback-row button {
  border: 1px solid var(--border-tech);
  border-radius: 8px;
  background: var(--bg-card);
  color: var(--text-sub);
  padding: 6px 12px;
  cursor: pointer;
  transition:
    background 0.2s,
    border-color 0.2s,
    color 0.2s,
    box-shadow 0.2s;
}
.goal-presets button {
  min-height: 76px;
  padding: 12px 14px;
  border-radius: 10px;
  text-align: left;
}
.goal-presets strong,
.goal-presets span {
  display: block;
}
.goal-presets strong {
  margin-bottom: 4px;
  color: var(--text-main);
  font-size: 0.92rem;
  font-weight: 600;
}
.goal-presets span {
  font-size: 0.76rem;
  line-height: 1.45;
}
.goal-presets button:hover,
.feedback-row button:hover {
  background: var(--bg-subtle);
  border-color: #d4d4d8;
}
.goal-presets button.active,
.feedback-row button.active {
  color: var(--accent-lime);
  border-color: rgb(var(--accent-rgb) / 0.55);
  background: rgb(var(--accent-rgb) / 0.05);
  box-shadow: var(--shadow-glow-lime);
}
.goal-presets button.active strong {
  color: var(--accent-lime);
}
.agent-run-btn {
  border: 0;
  border-radius: 8px;
  padding: 12px 18px;
  background: var(--accent-lime);
  color: var(--text-inverse);
  font-size: 0.95rem;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}
.agent-run-btn:hover:not(:disabled) {
  background: #4338ca;
}
.agent-run-btn:disabled,
.follow-up-box button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}
.evidence-search {
  margin: 18px 0 24px;
}
.evidence-search-form {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 8px;
}
.evidence-search-form input {
  min-width: 0;
  border: 1px solid var(--border-tech);
  border-radius: 8px;
  background: var(--bg-card);
  color: var(--text-main);
  padding: 9px 12px;
  outline: none;
  transition:
    border-color 0.2s,
    box-shadow 0.2s;
}
.evidence-search-form input:focus {
  border-color: rgb(var(--accent-rgb) / 0.6);
  box-shadow: var(--shadow-glow-lime);
}
.evidence-search-form input:focus-visible {
  outline: none;
}
.evidence-search-form button,
.evidence-search-results button {
  border: 1px solid var(--border-tech);
  border-radius: 8px;
  background: var(--bg-card);
  color: var(--text-main);
  padding: 8px 12px;
  cursor: pointer;
  transition:
    background 0.2s,
    border-color 0.2s;
}
.evidence-search-form button:hover,
.evidence-search-results button:hover {
  background: var(--bg-subtle);
  border-color: #d4d4d8;
}
.evidence-search-form button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}
.evidence-search-error {
  margin-top: 8px;
  color: var(--danger-text);
  font-size: 0.82rem;
}
.evidence-search-results {
  display: grid;
  gap: 6px;
  margin-top: 8px;
}
.evidence-search-results button {
  display: grid;
  grid-template-columns: 58px 70px minmax(0, 1fr);
  gap: 10px;
  text-align: left;
}
.evidence-search-results strong {
  color: var(--accent-lime);
  font-family: var(--font-mono);
  font-size: 0.82rem;
  font-variant-numeric: tabular-nums;
}
.evidence-search-results small {
  color: var(--text-sub);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.evidence-search-results span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.agent-running {
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.agent-running .loading-state {
  min-height: 210px;
  height: auto;
}
.loading-state p {
  max-width: 34rem;
  text-align: center;
}
.stream-offline {
  color: var(--danger-text);
  font-size: 0.82rem;
}
.loading-hint {
  color: var(--text-sub);
  font-size: 0.8rem;
}
.agent-inspector {
  margin-top: 28px;
  border-top: 1px solid var(--border-tech);
  padding-top: 12px;
}
.agent-inspector summary {
  color: var(--text-sub);
  cursor: pointer;
  font-size: 0.9rem;
  font-weight: 600;
  padding: 8px 0;
}
.agent-inspector summary:hover {
  color: var(--text-main);
}
.agent-inspector-content {
  padding-top: 12px;
}
.agent-meta-block {
  margin-bottom: 14px;
  padding: 14px 16px;
  border: 1px solid var(--border-tech);
  border-radius: 10px;
  background: var(--bg-subtle);
}
.meta-label {
  display: block;
  color: var(--text-sub);
  font-size: 0.75rem;
  font-weight: 600;
  letter-spacing: 0.02em;
  margin-bottom: 10px;
}
.agent-meta-block ol {
  padding-left: 20px;
  color: var(--text-main);
}
.agent-meta-block li {
  margin: 7px 0;
}
.plan-editor {
  display: grid;
  gap: 8px;
  margin-top: 12px;
}
.plan-editor-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 34px;
  gap: 8px;
}
.plan-editor input {
  min-width: 0;
  border: 1px solid var(--border-tech);
  border-radius: 8px;
  background: var(--bg-card);
  color: var(--text-main);
  padding: 8px 10px;
}
.plan-editor button,
.plan-edit-trigger {
  border: 1px solid var(--border-tech);
  border-radius: 8px;
  background: var(--bg-card);
  color: var(--text-main);
  padding: 6px 10px;
  cursor: pointer;
  transition:
    background 0.2s,
    border-color 0.2s;
}
.plan-editor button:hover,
.plan-edit-trigger:hover {
  background: var(--bg-subtle);
  border-color: #d4d4d8;
}
.plan-editor-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
.plan-edit-trigger {
  margin-top: 8px;
}
.stage-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.stage-list span,
.quality-row span {
  border: 1px solid var(--border-tech);
  border-radius: 999px;
  background: var(--bg-card);
  padding: 3px 10px;
  color: var(--text-sub);
  font-size: 0.76rem;
}
.quality-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.follow-up-box {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 10px;
  margin-top: 24px;
}
.follow-up-box textarea {
  min-height: 76px;
}
.follow-up-box button {
  align-self: stretch;
  min-width: 76px;
  border: 0;
  border-radius: 10px;
  background: var(--accent-lime);
  color: var(--text-inverse);
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}
.follow-up-box button:hover:not(:disabled) {
  background: #4338ca;
}
.feedback-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 18px;
  color: var(--text-sub);
  font-size: 0.85rem;
}
.feedback-row button {
  border-radius: 999px;
  padding: 4px 12px;
}

/* 登录框 */
.auth-backdrop {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(15, 23, 42, 0.35);
  backdrop-filter: blur(4px);
  z-index: 2000;
  display: flex;
  justify-content: center;
  align-items: center;
}
.auth-panel {
  width: 400px;
  max-width: 90vw;
  overflow: hidden;
  background: var(--bg-card);
  border: 1px solid var(--border-tech);
  border-radius: 16px;
  box-shadow:
    0 24px 48px -12px rgba(15, 23, 42, 0.18),
    0 2px 6px rgba(15, 23, 42, 0.06);
  display: flex;
  flex-direction: column;
  animation: slideUpFade 0.3s forwards;
}
.auth-header {
  padding: 22px 24px 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.auth-title {
  font-family: var(--font-display);
  font-size: 1.25rem;
  color: var(--text-main);
  font-weight: 600;
  letter-spacing: -0.01em;
}
.auth-body {
  padding: 20px 24px 24px;
}
.input-group {
  margin-bottom: 16px;
}
.input-group label {
  display: block;
  font-family: var(--font-sans);
  color: var(--text-main);
  font-size: 0.85rem;
  font-weight: 500;
  margin-bottom: 6px;
}
.input-group input {
  width: 100%;
  background: var(--bg-card);
  border: 1px solid var(--border-tech);
  border-radius: 8px;
  padding: 10px 12px;
  color: var(--text-main);
  font-family: var(--font-sans);
  font-size: 0.95rem;
  outline: none;
  transition:
    border-color 0.2s,
    box-shadow 0.2s;
}
.input-group input:focus {
  border-color: rgb(var(--accent-rgb) / 0.6);
  box-shadow: var(--shadow-glow-lime);
}
.input-group input:focus-visible {
  outline: none;
}
.cyber-btn {
  width: 100%;
  margin: 8px 0 18px;
  padding: 11px;
  border: none;
  border-radius: 8px;
  background: var(--accent-lime);
  color: var(--text-inverse);
  font-family: var(--font-sans);
  font-size: 0.95rem;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}
.cyber-btn:hover:not(:disabled) {
  background: #4338ca;
}
.cyber-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.auth-toggle {
  text-align: center;
  font-size: 0.85rem;
  font-family: var(--font-sans);
  color: var(--text-sub);
}
.toggle-link {
  background: none;
  border: none;
  color: var(--accent-lime);
  cursor: pointer;
  font-weight: 600;
  margin-left: 4px;
  text-decoration: none;
}
.toggle-link:hover {
  text-decoration: underline;
}
.auth-msg {
  margin-top: 15px;
  text-align: center;
  font-family: var(--font-sans);
  font-size: 0.8rem;
  color: var(--accent-lime);
}
.auth-msg.error {
  color: var(--danger-text);
}

.url-input-box input:disabled,
.url-go-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

@media (max-width: 720px) {
  .navbar {
    padding: 0.8rem 0;
  }
  .nav-content {
    padding: 0 1rem;
  }
  .brand-do,
  .brand-video {
    font-size: 1.25rem;
  }
  .status-pill {
    display: none;
  }
  .auth-btn {
    padding: 6px 10px;
  }
  .main-container {
    padding: 2.5rem 1rem;
  }
  .hero-section {
    margin-bottom: 3rem;
  }
  .slogan-main {
    font-size: 2rem;
  }
  .slogan-sub {
    margin-bottom: 2rem;
  }
  .upload-magnet.processing {
    height: auto;
    min-height: 260px;
  }
  .split-container {
    grid-template-columns: 1fr;
  }
  .skew-pane {
    min-height: 200px;
  }
  .card-grid {
    grid-template-columns: 1fr;
  }
  .section-header {
    align-items: stretch;
    flex-direction: column;
  }
  .library-search {
    width: 100%;
  }
  .sidebar-panel {
    width: 100%;
    max-width: 100vw;
    right: -100vw;
  }
  .sidebar-header {
    padding: 16px 18px;
  }
  .sidebar-title {
    font-size: 1rem;
    max-width: calc(100vw - 70px);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .sidebar-body {
    padding: 20px 16px;
  }
  .video-evidence {
    margin: -20px -16px 22px;
  }
  .video-evidence p,
  .video-evidence-loading {
    padding-left: 16px;
    padding-right: 16px;
  }
  .goal-presets {
    grid-template-columns: 1fr;
  }
  .goal-presets button {
    min-height: 68px;
  }
  .result-actions {
    justify-content: stretch;
  }
  .result-actions button {
    flex: 1;
    padding: 9px 4px;
    font-size: 0.76rem;
  }
  .evidence-search-form {
    grid-template-columns: 1fr;
  }
  .evidence-search-results button {
    grid-template-columns: 56px minmax(0, 1fr);
  }
  .evidence-search-results small {
    display: none;
  }
  .follow-up-box {
    grid-template-columns: 1fr;
  }
  .follow-up-box button {
    min-height: 44px;
  }
  .upload-resume {
    flex-direction: column;
    align-items: stretch;
    text-align: center;
  }
  .upload-resume button {
    min-height: 40px;
  }
  .busy-stat,
  .busy-warning {
    max-width: 92%;
  }
  /*
    移动端侧栏铺满整屏，背景还能滚动会非常割裂，这里锁住。
    只在窄屏生效：移动端滚动条是浮层式的，隐藏溢出不会让内容横向跳动；
    桌面端滚动条占布局宽度，锁滚动会带来 15px 左右的位移，所以不动。
  */
  body.overlay-open {
    overflow: hidden;
  }
}

@media (prefers-reduced-motion: reduce) {
  *,
  *::before,
  *::after {
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
    scroll-behavior: auto !important;
    transition-duration: 0.01ms !important;
  }
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
@keyframes slideUpFade {
  from {
    opacity: 0;
    transform: translateY(40px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
@keyframes pulse-lime {
  0% {
    opacity: 0.5;
    box-shadow: none;
  }
  100% {
    opacity: 1;
    box-shadow: none;
  }
}
@keyframes blink {
  50% {
    opacity: 0.5;
  }
}
</style>
