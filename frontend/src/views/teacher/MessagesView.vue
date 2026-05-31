<template>
  <div class="page-container">
    <div class="page-header">
      <h1 class="page-title">家校沟通</h1>
      <div class="header-actions">
        <el-button @click="showQuietHours = true">
          <el-icon><Clock /></el-icon>
          免打扰设置
        </el-button>
        <el-button type="primary" @click="showNewConv = true">
          <el-icon><Plus /></el-icon>
          新建会话
        </el-button>
      </div>
    </div>

    <div class="message-layout">
      <!-- 会话列表 -->
      <div class="conversation-panel">
        <div class="conv-search">
          <el-input v-model="convSearch" placeholder="搜索会话..." :prefix-icon="Search" clearable />
        </div>
        <div class="conv-list" v-loading="convLoading">
          <div v-if="filteredConversations.length === 0 && !convLoading" class="empty-state">
            <el-empty description="暂无会话" :image-size="80" />
          </div>
          <div
            v-for="conv in filteredConversations"
            :key="conv.id"
            class="conv-item"
            :class="{ active: selectedConv?.id === conv.id }"
            @click="selectConversation(conv)"
          >
            <div class="conv-avatar">
              <el-avatar :size="44">{{ conv.parent_name?.charAt(0) || '家' }}</el-avatar>
            </div>
            <div class="conv-info">
              <div class="conv-top">
                <span class="conv-name">{{ conv.parent_name }}</span>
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
      </div>

      <!-- 聊天区域 -->
      <div class="chat-panel" v-if="selectedConv">
        <div class="chat-header">
          <div class="chat-header-info">
            <el-avatar :size="36">{{ selectedConv.parent_name?.charAt(0) || '家' }}</el-avatar>
            <div class="chat-header-text">
              <div class="chat-header-name">{{ selectedConv.parent_name }}</div>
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
            <el-checkbox v-model="isUrgent" class="urgent-checkbox">标记为紧急</el-checkbox>
          </div>
          <div class="input-row input-area-row">
            <el-input
              v-model="inputText"
              type="textarea"
              :rows="3"
              placeholder="输入消息内容..."
              @keydown.enter.exact.prevent="sendMessage"
            />
            <el-button type="primary" :disabled="!inputText.trim()" @click="sendMessage" :loading="sending">
              <el-icon><Promotion /></el-icon>
              发送
            </el-button>
          </div>
        </div>
      </div>

      <!-- 无会话选中状态 -->
      <div class="chat-panel chat-placeholder" v-else>
        <el-empty description="选择一个会话开始沟通" :image-size="100" />
      </div>
    </div>

    <!-- 新建会话对话框 -->
    <el-dialog v-model="showNewConv" title="新建会话" width="480px" :close-on-click-modal="false">
      <el-form label-width="80px">
        <el-form-item label="选择家长">
          <el-select v-model="newConvForm.parentUserId" placeholder="请选择家长" filterable style="width: 100%">
            <el-option
              v-for="p in parentOptions"
              :key="p.userId"
              :label="p.realName + ' (' + p.studentName + ')'"
              :value="p.userId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="关联学生">
          <el-input :model-value="newConvStudentName" disabled placeholder="自动关联" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showNewConv = false">取消</el-button>
        <el-button type="primary" @click="createConversation" :loading="creatingConv">创建会话</el-button>
      </template>
    </el-dialog>

    <!-- 免打扰设置对话框 -->
    <el-dialog v-model="showQuietHours" title="免打扰时段设置" width="560px" :close-on-click-modal="false">
      <el-table :data="quietHoursData" border>
        <el-table-column prop="weekdayLabel" label="星期" width="100" />
        <el-table-column label="开始时间" width="160">
          <template #default="{ row }">
            <el-time-picker
              v-model="row.startTime"
              format="HH:mm"
              value-format="HH:mm"
              placeholder="开始时间"
              style="width: 130px"
            />
          </template>
        </el-table-column>
        <el-table-column label="结束时间" width="160">
          <template #default="{ row }">
            <el-time-picker
              v-model="row.endTime"
              format="HH:mm"
              value-format="HH:mm"
              placeholder="结束时间"
              style="width: 130px"
            />
          </template>
        </el-table-column>
        <el-table-column label="启用" width="80" align="center">
          <template #default="{ row }">
            <el-switch v-model="row.enabled" />
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="showQuietHours = false">取消</el-button>
        <el-button type="primary" @click="saveQuietHours" :loading="savingQuiet">保存设置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Clock, Plus, Search, User, Promotion } from '@element-plus/icons-vue'
import { messagesApi } from '@/api/messages'

// --- 会话列表 ---
const convLoading = ref(false)
const conversations = ref([])
const selectedConv = ref(null)
const convSearch = ref('')

const filteredConversations = computed(() => {
  if (!convSearch.value) return conversations.value
  const q = convSearch.value.toLowerCase()
  return conversations.value.filter(c =>
    c.parent_name?.toLowerCase().includes(q) ||
    c.student_name?.toLowerCase().includes(q)
  )
})

const loadConversations = async () => {
  convLoading.value = true
  try {
    conversations.value = await messagesApi.getConversations()
  } catch { /* handled by interceptor */ }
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

// Infer current user id from auth store (userInfo from login)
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
  // Mark unread as read
  if (conv.unread_count > 0) {
    try {
      await messagesApi.markAsRead(conv.id)
      conv.unread_count = 0
      // Update in list
      const idx = conversations.value.findIndex(c => c.id === conv.id)
      if (idx >= 0) conversations.value[idx].unread_count = 0
    } catch { /* ignore */ }
  }
  nextTick(() => scrollToBottom())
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
    // Reload messages
    await loadMessages(selectedConv.value.id)
    nextTick(() => scrollToBottom())
    // Refresh conversation list to update last_message_at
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
const newConvForm = ref({ parentUserId: null })
const parentOptions = ref([])

const newConvStudentName = computed(() => {
  const p = parentOptions.value.find(o => o.userId === newConvForm.value.parentUserId)
  return p?.studentName || ''
})

const createConversation = async () => {
  if (!newConvForm.value.parentUserId) {
    ElMessage.warning('请选择家长')
    return
  }
  creatingConv.value = true
  try {
    // teacherUserId is current user, parentUserId from selection
    // We need studentId - derive from parent options
    const p = parentOptions.value.find(o => o.userId === newConvForm.value.parentUserId)
    if (!p) {
      ElMessage.warning('请选择家长')
      return
    }
    await messagesApi.createConversation({
      studentId: p.studentId,
      parentUserId: p.userId,
      teacherUserId: currentUserId.value,
    })
    ElMessage.success('会话创建成功')
    showNewConv.value = false
    newConvForm.value.parentUserId = null
    await loadConversations()
  } catch { /* handled */ }
  finally { creatingConv.value = false }
}

const loadParentsForNewConv = async () => {
  try {
    const contacts = await messagesApi.getContacts()
    if (Array.isArray(contacts)) {
      parentOptions.value = contacts.map(c => ({
        userId: c.user_id || c.userId,
        realName: c.real_name || c.realName,
        studentId: c.student_id || c.studentId,
        studentName: c.student_name || c.studentName,
      }))
    }
  } catch (e) {
    console.warn('Cannot load contacts', e)
  }
}

// --- 免打扰 ---
const showQuietHours = ref(false)
const savingQuiet = ref(false)
const weekLabels = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
const quietHoursData = ref(
  weekLabels.map((label, i) => ({
    weekday: i + 1,
    weekdayLabel: label,
    startTime: '',
    endTime: '',
    enabled: false,
  }))
)

const loadQuietHours = async () => {
  try {
    const data = await messagesApi.getQuietHours()
    if (Array.isArray(data)) {
      data.forEach(item => {
        const idx = quietHoursData.value.findIndex(q => q.weekday === item.weekday)
        if (idx >= 0) {
          quietHoursData.value[idx].startTime = item.start_time?.substring(0, 5) || ''
          quietHoursData.value[idx].endTime = item.end_time?.substring(0, 5) || ''
          quietHoursData.value[idx].enabled = !!item.enabled
        }
      })
    }
  } catch { /* ignore */ }
}

const saveQuietHours = async () => {
  savingQuiet.value = true
  try {
    for (const item of quietHoursData.value) {
      await messagesApi.setQuietHours({
        weekday: item.weekday,
        startTime: item.startTime || '00:00',
        endTime: item.endTime || '00:00',
        enabled: item.enabled,
      })
    }
    ElMessage.success('免打扰设置已保存')
    showQuietHours.value = false
  } catch { /* handled */ }
  finally { savingQuiet.value = false }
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

// --- Refresh polling (every 30s) ---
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
  await loadConversations()
  await loadParentsForNewConv()
  await loadQuietHours()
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
  height: calc(100vh - var(--header-height) - 48px);
  gap: var(--spacing-md);
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;

  .page-title {
    margin-bottom: 0;
  }

  .header-actions {
    display: flex;
    gap: var(--spacing-sm);
  }
}

.message-layout {
  flex: 1;
  display: flex;
  background: var(--color-white);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  overflow: hidden;
  min-height: 0;
}

// --- Conversation Panel ---
.conversation-panel {
  width: 320px;
  border-right: 1px solid var(--color-border);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.conv-search {
  padding: var(--spacing-md);
  border-bottom: 1px solid var(--color-border);
}

.conv-list {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
}

.empty-state {
  padding: 40px 0;
  display: flex;
  justify-content: center;
}

.conv-item {
  display: flex;
  align-items: center;
  padding: var(--spacing-md);
  gap: var(--spacing-sm);
  cursor: pointer;
  transition: background 0.15s;
  border-bottom: 1px solid var(--color-border);

  &:hover {
    background: rgba(42, 92, 130, 0.03);
  }

  &.active {
    background: rgba(42, 92, 130, 0.08);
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
  font-size: 14px;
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
  font-size: 12px;
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  gap: 2px;

  .el-icon {
    font-size: 13px;
  }
}

// --- Chat Panel ---
.chat-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.chat-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
}

.chat-header {
  padding: var(--spacing-md);
  border-bottom: 1px solid var(--color-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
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

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: var(--spacing-md);
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
  min-height: 0;
  background: var(--color-bg);
}

.empty-chat {
  padding: 40px 0;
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
  max-width: 65%;
  background: var(--color-white);
  border-radius: var(--radius-md);
  padding: var(--spacing-sm) var(--spacing-md);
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
  font-size: 14px;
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

.msg-status {
  color: var(--color-text-disabled);
}

// --- Chat Input ---
.chat-input {
  border-top: 1px solid var(--color-border);
  padding: var(--spacing-md);
  flex-shrink: 0;
}

.input-row {
  margin-bottom: var(--spacing-sm);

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

.urgent-checkbox {
  height: auto;
}
</style>
