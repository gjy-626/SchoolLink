<template>
  <div class="page-container">
    <!-- 会话列表视图 -->
    <template v-if="!selectedConv">
      <div class="page-header">
        <h2 class="section-title">家校沟通</h2>
        <el-button type="primary" size="small" @click="showNewConv = true">
          <el-icon><Plus /></el-icon>
          新会话
        </el-button>
      </div>

      <div class="conv-list" v-loading="convLoading">
        <div v-if="conversations.length === 0 && !convLoading" class="empty-state">
          <el-empty description="暂无沟通会话" :image-size="100" />
          <el-button type="primary" @click="showNewConv = true">发起新会话</el-button>
        </div>
        <div
          v-for="conv in conversations"
          :key="conv.id"
          class="conv-item"
          @click="selectConversation(conv)"
        >
          <div class="conv-avatar">
            <el-avatar :size="48">{{ conv.teacher_name?.charAt(0) || '老' }}</el-avatar>
          </div>
          <div class="conv-info">
            <div class="conv-top">
              <span class="conv-name">{{ conv.teacher_name }}</span>
              <span class="conv-time">{{ formatTime(conv.last_message_at) }}</span>
            </div>
            <div class="conv-bottom">
              <span class="conv-student">
                <el-icon><User /></el-icon>
                {{ conv.student_name }}
              </span>
              <el-badge v-if="conv.unread_count > 0" :value="conv.unread_count" :max="99" />
            </div>
          </div>
        </div>
      </div>
    </template>

    <!-- 聊天详情视图 -->
    <template v-else>
      <div class="chat-header">
        <el-button text @click="backToList">
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <div class="chat-header-info">
          <el-avatar :size="36">{{ selectedConv.teacher_name?.charAt(0) || '老' }}</el-avatar>
          <div class="chat-header-text">
            <div class="chat-header-name">{{ selectedConv.teacher_name }}</div>
            <div class="chat-header-student">
              <el-icon><User /></el-icon>
              {{ selectedConv.student_name }}
            </div>
          </div>
        </div>
      </div>

      <div class="chat-messages" ref="chatMessagesRef" v-loading="msgLoading">
        <div v-if="messages.length === 0 && !msgLoading" class="empty-chat">
          <el-empty description="暂无消息，发送第一条消息吧" :image-size="60" />
        </div>
        <div
          v-for="msg in messages"
          :key="msg.id"
          class="message-item"
          :class="{ 'is-self': msg.sender_user_id === currentUserId, 'is-system': msg.message_type === 'system' }"
        >
          <template v-if="msg.message_type === 'system'">
            <div class="system-msg">{{ msg.message_content }}</div>
          </template>
          <template v-else>
            <div class="msg-bubble" :class="{ 'bubble-self': msg.sender_user_id === currentUserId }">
              <div class="msg-content">{{ msg.message_content }}</div>
              <div class="msg-meta">
                <el-tag v-if="msg.is_urgent" size="small" type="danger" effect="dark">紧急</el-tag>
                <span class="msg-time">{{ formatTime(msg.sent_at) }}</span>
                <span v-if="msg.sender_user_id === currentUserId" class="msg-status">
                  {{ msg.read_at ? '已读' : msg.delivery_status === 'delivered' ? '已送达' : '已发送' }}
                </span>
              </div>
            </div>
          </template>
        </div>
      </div>

      <div class="chat-input">
        <div class="input-row">
          <el-checkbox v-model="isUrgent" size="small">紧急</el-checkbox>
        </div>
        <div class="input-row input-area-row">
          <el-input
            v-model="inputText"
            type="textarea"
            :rows="2"
            placeholder="输入消息..."
            @keydown.enter.exact.prevent="sendMessage"
          />
          <el-button type="primary" :disabled="!inputText.trim()" @click="sendMessage" :loading="sending">
            发送
          </el-button>
        </div>
      </div>
    </template>

    <!-- 新建会话对话框 -->
    <el-dialog v-model="showNewConv" title="新建会话" width="92%" :close-on-click-modal="false" top="15vh">
      <el-form label-width="70px" label-position="top">
        <el-form-item label="选择孩子">
          <el-select v-model="newConvForm.selectedChild" placeholder="请选择孩子" style="width: 100%" @change="onChildChange">
            <el-option
              v-for="child in childrenOptions"
              :key="child.studentId"
              :label="child.studentName"
              :value="child.studentId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="选择老师">
          <el-select v-model="newConvForm.teacherUserId" placeholder="请选择老师" style="width: 100%" :disabled="!newConvForm.selectedChild">
            <el-option
              v-for="t in availableTeachers"
              :key="t.teacherUserId"
              :label="t.teacherName + (t.subjectName ? ' (' + t.subjectName + ')' : '')"
              :value="t.teacherUserId"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showNewConv = false">取消</el-button>
        <el-button type="primary" @click="createConversation" :loading="creatingConv">创建会话</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, User, ArrowLeft } from '@element-plus/icons-vue'
import { messagesApi } from '@/api/messages'
import { studentApi } from '@/api/students'
import { dashboardApi } from '@/api/dashboard'

// --- 会话列表 ---
const convLoading = ref(false)
const conversations = ref([])
const myStudents = ref([])
const selectedConv = ref(null)

const loadConversations = async () => {
  convLoading.value = true
  try {
    conversations.value = await messagesApi.getConversations()
  } catch { /* handled */ }
  finally { convLoading.value = false }
}

// --- 消息 ---
const messages = ref([])
const msgLoading = ref(false)
const chatMessagesRef = ref(null)
const inputText = ref('')
const isUrgent = ref(false)
const sending = ref(false)
const currentUserId = ref(null)

try {
  const raw = localStorage.getItem('userInfo')
  if (raw) {
    const info = JSON.parse(raw)
    currentUserId.value = info.userId || info.id
  }
} catch { /* ignore */ }

const selectConversation = async (conv) => {
  selectedConv.value = conv
  await loadMessages(conv.id)
  if (conv.unread_count > 0) {
    try {
      await messagesApi.markAsRead(conv.id)
      conv.unread_count = 0
      const idx = conversations.value.findIndex(c => c.id === conv.id)
      if (idx >= 0) conversations.value[idx].unread_count = 0
    } catch { /* ignore */ }
  }
  nextTick(() => scrollToBottom())
}

const backToList = () => {
  selectedConv.value = null
  messages.value = []
  loadConversations()
}

const loadMessages = async (convId) => {
  msgLoading.value = true
  try {
    messages.value = await messagesApi.getRecords(convId)
  } catch { /* handled */ }
  finally { msgLoading.value = false }
}

const sendMessage = async () => {
  const text = inputText.value.trim()
  if (!text || !selectedConv.value) return
  sending.value = true
  try {
    await messagesApi.sendMessage(selectedConv.value.id, {
      messageType: 'text',
      messageContent: text,
      isUrgent: isUrgent.value,
    })
    inputText.value = ''
    isUrgent.value = false
    await loadMessages(selectedConv.value.id)
    nextTick(() => scrollToBottom())
    await loadConversations()
  } catch { /* handled */ }
  finally { sending.value = false }
}

const scrollToBottom = () => {
  const el = chatMessagesRef.value
  if (el) el.scrollTop = el.scrollHeight
}

// --- 新建会话 ---
const showNewConv = ref(false)
const creatingConv = ref(false)
const newConvForm = ref({ selectedChild: null, teacherUserId: null })
const availableTeachers = ref([])

const childrenOptions = computed(() => {
  return myStudents.value.map(s => ({
    studentId: s.id,
    studentName: s.student_name,
  }))
})

const onChildChange = async (studentId) => {
  newConvForm.value.teacherUserId = null
  if (!studentId) { availableTeachers.value = []; return }
  try {
    const list = await dashboardApi.getStudentTeachers(studentId) || []
    availableTeachers.value = list.map(t => ({
      teacherUserId: t.teacher_user_id,
      teacherName: t.teacher_name,
      subjectName: t.subject_name,
    }))
  } catch { availableTeachers.value = [] }
}

const createConversation = async () => {
  if (!newConvForm.value.selectedChild) {
    ElMessage.warning('请选择孩子')
    return
  }
  if (!newConvForm.value.teacherUserId) {
    ElMessage.warning('请选择老师')
    return
  }
  creatingConv.value = true
  try {
    await messagesApi.createConversation({
      studentId: newConvForm.value.selectedChild,
      parentUserId: currentUserId.value,
      teacherUserId: newConvForm.value.teacherUserId,
    })
    ElMessage.success('会话创建成功')
    showNewConv.value = false
    newConvForm.value = { selectedChild: null, teacherUserId: null }
    await loadConversations()
  } catch { /* handled */ }
  finally { creatingConv.value = false }
}

// --- Utils ---
const formatTime = (dt) => {
  if (!dt) return ''
  const d = new Date(dt)
  const now = new Date()
  const pad = n => String(n).padStart(2, '0')
  const time = `${pad(d.getHours())}:${pad(d.getMinutes())}`
  if (d.toDateString() === now.toDateString()) return time
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${time}`
}

// --- Polling ---
let pollTimer = null
const startPolling = () => {
  pollTimer = setInterval(async () => {
    await loadConversations()
    if (selectedConv.value) {
      await loadMessages(selectedConv.value.id)
    }
  }, 30000)
}

onMounted(async () => {
  try { myStudents.value = await studentApi.getMyStudents() || []; } catch { /* */ }
  await loadConversations()
  startPolling()
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped lang="scss">
.page-container {
  display: flex;
  flex-direction: column;
  height: 100%;
}

// --- Header ---
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--spacing-lg) var(--spacing-md) var(--spacing-sm);
}

.section-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

// --- Conversation List ---
.conv-list {
  flex: 1;
  overflow-y: auto;
  padding: 0 var(--spacing-md);
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 60px 0;
  gap: var(--spacing-md);
}

.conv-item {
  display: flex;
  align-items: center;
  padding: var(--spacing-md) 0;
  gap: var(--spacing-sm);
  border-bottom: 1px solid var(--color-border);
  cursor: pointer;
  transition: background 0.15s;

  &:active {
    background: rgba(42, 92, 130, 0.03);
  }
}

.conv-avatar {
  flex-shrink: 0;
}

.conv-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.conv-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.conv-name {
  font-weight: 600;
  font-size: 15px;
  color: var(--color-text-primary);
}

.conv-time {
  font-size: 12px;
  color: var(--color-text-disabled);
  flex-shrink: 0;
}

.conv-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.conv-student {
  font-size: 13px;
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  gap: 2px;

  .el-icon {
    font-size: 14px;
  }
}

// --- Chat Header ---
.chat-header {
  padding: var(--spacing-sm) var(--spacing-md);
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  background: var(--color-white);
  border-bottom: 1px solid var(--color-border);
  flex-shrink: 0;
}

.chat-header-info {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
}

.chat-header-text {
  display: flex;
  flex-direction: column;
}

.chat-header-name {
  font-weight: 600;
  font-size: 15px;
  color: var(--color-text-primary);
}

.chat-header-student {
  font-size: 12px;
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  gap: 2px;
}

// --- Chat Messages ---
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: var(--spacing-md);
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
  background: var(--color-bg);
  min-height: 0;
}

.empty-chat {
  padding: 60px 0;
  display: flex;
  justify-content: center;
}

.message-item {
  display: flex;

  &.is-self {
    justify-content: flex-end;
  }

  &.is-system {
    justify-content: center;
  }
}

.system-msg {
  font-size: 12px;
  color: var(--color-text-disabled);
  background: rgba(0, 0, 0, 0.04);
  padding: 4px 12px;
  border-radius: var(--radius-xs);
}

.msg-bubble {
  max-width: 75%;
  background: var(--color-white);
  border-radius: var(--radius-md);
  padding: 10px 14px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);

  &.bubble-self {
    background: var(--color-primary);
    color: white;

    .msg-time, .msg-status {
      color: rgba(255, 255, 255, 0.8);
    }
  }
}

.msg-content {
  font-size: 15px;
  line-height: 1.6;
  word-break: break-word;
  white-space: pre-wrap;
}

.msg-meta {
  display: flex;
  align-items: center;
  gap: var(--spacing-xs);
  margin-top: 4px;
  font-size: 11px;
  color: var(--color-text-disabled);
}

// --- Chat Input ---
.chat-input {
  border-top: 1px solid var(--color-border);
  padding: var(--spacing-sm) var(--spacing-md);
  background: var(--color-white);
  flex-shrink: 0;
  padding-bottom: calc(var(--spacing-sm) + env(safe-area-inset-bottom, 0px));
}

.input-row {
  margin-bottom: var(--spacing-xs);

  &:last-child {
    margin-bottom: 0;
  }
}

.input-area-row {
  display: flex;
  gap: var(--spacing-sm);
  align-items: flex-end;

  .el-textarea {
    flex: 1;
  }
}
</style>
