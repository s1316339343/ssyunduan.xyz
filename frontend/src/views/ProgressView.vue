<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  BookOpenCheck,
  CalendarDays,
  CheckCircle2,
  Circle,
  Flame,
  GraduationCap,
  Sparkles,
  Target,
} from 'lucide-vue-next'
import PageHeader from '../components/PageHeader.vue'
import { api } from '../api/client'
import type { ProgressData, StudyProgress } from '../types'
import { relativeTime } from '../utils/format'

const fallback: ProgressData = {
  profile: {
    examCode: '22408',
    subjects: '数学二 · 英语二 · 408',
    motto: '把每一天的进度，攒成上岸的路。',
  },
  entries: [],
}

const data = ref<ProgressData>(fallback)
const loading = ref(true)
const error = ref('')
const filter = ref('全部')

const profile = computed(() => data.value.profile || fallback.profile)
const entries = computed(() => data.value.entries || [])
const subjects = computed(() => {
  const fromProfile = (profile.value.subjects || '')
    .split(/[·,，/、]/)
    .map((item) => item.trim())
    .filter(Boolean)
  const fromEntries = entries.value.map((entry) => entry.subject).filter(Boolean)
  return Array.from(new Set([...fromProfile, ...fromEntries]))
})
const filtered = computed(() =>
  filter.value === '全部'
    ? entries.value
    : entries.value.filter((entry) => entry.subject === filter.value),
)
const totalRounds = computed(() =>
  entries.value.reduce((sum, entry) => sum + (Number(entry.round) || 0), 0),
)
const activeDays = computed(() => new Set(entries.value.map((entry) => entry.studyDate)).size)
const completedCount = computed(() => entries.value.filter((entry) => entry.completed).length)
const latest = computed(() => entries.value[0])

function monthDay(value: string): string {
  if (!value) return '--.--'
  const parts = value.split('-')
  return parts.length >= 3 ? `${parts[1]}.${parts[2]}` : value
}

function weekday(value: string): string {
  const date = new Date(`${value}T12:00:00`)
  if (Number.isNaN(date.getTime())) return ''
  return ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][date.getDay()]
}

function timeLabel(value: string): string {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const now = new Date()
  const sameDay = date.toDateString() === now.toDateString()
  const yesterday = new Date(now)
  yesterday.setDate(now.getDate() - 1)
  const isYesterday = date.toDateString() === yesterday.toDateString()
  const clock = `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
  if (sameDay) return `今天 ${clock}`
  if (isYesterday) return `昨天 ${clock}`
  return `${monthDay(`${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`)} ${clock}`
}

function entryTone(entry: StudyProgress): string {
  if (!entry.completed) return 'ongoing'
  return 'done'
}

onMounted(async () => {
  try {
    data.value = await api.progress()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '考研进度加载失败'
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page progress-page">
    <div class="container">
      <PageHeader
        align="center"
        eyebrow="KAOYAN LOG"
        title="考研进度"
        subtitle="不公开院校，只公开进度。把每一个完成的今天，留成一页可以回看的记录。"
      />

      <section class="exam-board glass-card">
        <div class="exam-seal">
          <span class="seal-label">目标代码</span>
          <strong>{{ profile.examCode }}</strong>
          <span class="seal-sub">不公开院校</span>
        </div>

        <div class="board-copy">
          <p class="eyebrow">NO SCHOOL, JUST PROGRESS</p>
          <h2>完成，比完美更重要。</h2>
          <p class="board-motto">{{ profile.motto }}</p>
          <div class="subject-chips">
            <span v-for="subject in subjects" :key="subject">{{ subject }}</span>
          </div>
        </div>

        <div class="board-stats">
          <div>
            <strong>{{ entries.length }}</strong>
            <span>次打卡</span>
          </div>
          <div>
            <strong>{{ totalRounds }}</strong>
            <span>累计轮次</span>
          </div>
          <div>
            <strong>{{ activeDays }}</strong>
            <span>记录天数</span>
          </div>
        </div>
      </section>

      <div v-if="error" class="error-box">{{ error }}</div>

      <div v-if="loading" class="loading-block">
        正在翻开考研日记<span class="loading-dots"><i></i><i></i><i></i></span>
      </div>

      <template v-else>
        <div class="progress-toolbar">
          <div class="filter-chips">
            <button type="button" :class="{ active: filter === '全部' }" @click="filter = '全部'">全部</button>
            <button
              v-for="subject in subjects"
              :key="subject"
              type="button"
              :class="{ active: filter === subject }"
              @click="filter = subject"
            >
              {{ subject }}
            </button>
          </div>
          <span class="toolbar-note">
            <Flame :size="13" /> 已完成 {{ completedCount }} 次 · 最近 {{ latest ? relativeTime(latest.createdAt) : '还没有记录' }}
          </span>
        </div>

        <section v-if="filtered.length" class="progress-feed">
          <article v-for="(entry, index) in filtered" :key="entry.id" class="progress-row">
            <div class="date-col">
              <strong>{{ monthDay(entry.studyDate) }}</strong>
              <span>{{ weekday(entry.studyDate) }}</span>
            </div>

            <div class="progress-card glass-card" :class="[entryTone(entry), { latest: index === 0 && filter === '全部' }]">
              <div class="card-head">
                <div class="card-title">
                  <div class="entry-tags">
                    <span class="subject-tag">{{ entry.subject || '全科' }}</span>
                    <span class="round-tag">第 {{ entry.round }} 轮</span>
                  </div>
                  <h2>
                    {{ entry.title }}
                    <CheckCircle2 v-if="entry.completed" :size="18" class="done-icon" />
                    <Circle v-else :size="17" class="ongoing-icon" />
                  </h2>
                </div>
                <span class="entry-status" :class="entryTone(entry)">
                  {{ entry.completed ? '已完成' : '进行中' }}
                </span>
              </div>

              <p v-if="entry.note" class="entry-note">{{ entry.note }}</p>

              <footer class="card-foot">
                <span><CalendarDays :size="12" /> {{ timeLabel(entry.createdAt) }}</span>
                <span class="entry-stamp">{{ entry.completed ? '已盖章 ✓' : '继续走' }}</span>
              </footer>
            </div>
          </article>
        </section>

        <div v-else class="empty-state glass-card progress-empty">
          <BookOpenCheck :size="34" />
          <h2>{{ filter === '全部' ? '第一页，等你来写。' : `还没有「${filter}」的记录。` }}</h2>
          <p>登录站长账号后，在内容管理里发布一条考研进度。</p>
        </div>

        <section class="progress-quote glass-card">
          <Target :size="24" />
          <p>“不公开院校，也不贩卖焦虑。<br />只把今天完成的事，如实记下来。”</p>
          <span><Sparkles :size="12" /> {{ profile.examCode }} / {{ profile.subjects }}</span>
          <GraduationCap :size="20" class="quote-cap" />
        </section>
      </template>
    </div>
  </div>
</template>

<style scoped>
.progress-page {
  padding-bottom: 56px;
}

.exam-board {
  display: grid;
  grid-template-columns: 178px minmax(0, 1fr) auto;
  align-items: center;
  gap: 24px;
  padding: 24px;
  margin-bottom: 22px;
  background:
    radial-gradient(circle at 82% 12%, rgba(255, 238, 199, 0.6), transparent 36%),
    rgba(255, 255, 255, 0.66);
}

.exam-seal {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 156px;
  padding: 18px;
  border: 1px dashed rgba(190, 138, 66, 0.5);
  border-radius: 16px;
  background: rgba(255, 250, 236, 0.82);
  transform: rotate(-1.5deg);
  box-shadow: inset 0 0 0 5px rgba(255, 255, 255, 0.55);
}

.seal-label {
  font-size: 9px;
  letter-spacing: 2px;
  color: #a4865a;
}

.exam-seal strong {
  margin: 5px 0 4px;
  font: 46px/1 'Times New Roman', serif;
  letter-spacing: 1px;
  color: #a9662f;
}

.seal-sub {
  font-size: 9px;
  color: #b08e68;
}

.board-copy h2 {
  margin: 5px 0 6px;
  font-size: clamp(22px, 2.5vw, 30px);
  color: #164452;
}

.board-motto {
  margin: 0 0 10px;
  font-size: 12px;
  line-height: 1.8;
  color: #6f8a93;
}

.subject-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.subject-chips span {
  padding: 5px 10px;
  border-radius: 999px;
  background: #fff5e3;
  color: #9c6b2d;
  font-size: 10px;
}

.board-stats {
  display: flex;
  gap: 18px;
  padding-left: 18px;
  border-left: 1px dashed rgba(48, 112, 131, 0.18);
}

.board-stats div {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 48px;
}

.board-stats strong {
  font: 30px/1.2 'Times New Roman', serif;
  color: #2b7b8e;
}

.board-stats span {
  margin-top: 3px;
  font-size: 9px;
  color: #8ba2aa;
}

.progress-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.filter-chips button {
  border: 1px solid rgba(190, 218, 225, 0.9);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.55);
  padding: 5px 11px;
  color: #6f8992;
  font-size: 10px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.filter-chips button:hover,
.filter-chips button.active {
  border-color: #8ccbd4;
  background: #e8f8fb;
  color: #247f96;
}

.toolbar-note {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex: none;
  font-size: 10px;
  color: #9aadb3;
}

.progress-feed {
  position: relative;
  display: grid;
  gap: 13px;
  padding-left: 82px;
}

.progress-feed::before {
  content: '';
  position: absolute;
  left: 31px;
  top: 12px;
  bottom: 12px;
  width: 1px;
  background: linear-gradient(#e2bd7c, rgba(226, 189, 124, 0.06));
}

.progress-row {
  position: relative;
}

.date-col {
  position: absolute;
  left: -82px;
  top: 18px;
  width: 60px;
  display: flex;
  flex-direction: column;
  align-items: center;
  color: #9b703b;
}

.date-col strong {
  font: 20px/1.2 'Times New Roman', serif;
  letter-spacing: 0.5px;
}

.date-col span {
  margin-top: 3px;
  font-size: 9px;
  color: #b6a083;
}

.progress-row::before {
  content: '';
  position: absolute;
  left: -55px;
  top: 24px;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #ecc47f;
  border: 2px solid #fff;
  box-shadow: 0 0 0 3px rgba(236, 196, 127, 0.18);
}

.progress-card {
  padding: 18px 20px;
  border-left: 3px solid #ecd09e;
  background: rgba(255, 255, 255, 0.82);
}

.progress-card.latest {
  border-left-color: #6bc4c8;
}

.progress-card.ongoing {
  border-left-color: #d9b48b;
}

.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.entry-tags {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-bottom: 4px;
}

.subject-tag,
.round-tag {
  padding: 3px 7px;
  border-radius: 999px;
  font-size: 9px;
}

.subject-tag {
  background: #e8f8fb;
  color: #2b8498;
}

.round-tag {
  background: #fff4e2;
  color: #a06f31;
}

.card-title h2 {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0;
  font-size: 17px;
  line-height: 1.55;
  color: #1d4f5e;
}

.done-icon {
  color: #3cad88;
  flex: none;
}

.ongoing-icon {
  color: #c3a177;
  flex: none;
}

.entry-status {
  flex: none;
  padding: 4px 8px;
  border-radius: 999px;
  font-size: 9px;
  white-space: nowrap;
}

.entry-status.done {
  background: #e6f8f0;
  color: #2f9a79;
}

.entry-status.ongoing {
  background: #fff4e7;
  color: #b17d40;
}

.entry-note {
  margin: 8px 0 0;
  padding: 9px 11px;
  border-radius: 9px;
  background: rgba(247, 251, 251, 0.8);
  font-size: 11.5px;
  line-height: 1.8;
  color: #64828b;
}

.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 11px;
  padding-top: 9px;
  border-top: 1px dashed rgba(48, 112, 131, 0.12);
  font-size: 9.5px;
  color: #9aadb3;
}

.card-foot span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.entry-stamp {
  color: #b58a51;
  font-family: 'Times New Roman', serif;
  letter-spacing: 1px;
}

.progress-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 42px 20px;
  text-align: center;
  color: #8ba2aa;
}

.progress-empty h2 {
  margin: 4px 0 0;
  font-size: 19px;
  color: #1d4f5e;
}

.progress-empty p {
  margin: 0;
  font-size: 11px;
}

.progress-quote {
  position: relative;
  margin-top: 24px;
  padding: 22px;
  text-align: center;
  color: #a37b48;
}

.progress-quote p {
  margin: 6px 0 8px;
  font-family: 'Times New Roman', Georgia, serif;
  font-size: 16px;
  line-height: 1.8;
  color: #4a707b;
}

.progress-quote > span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 9px;
  letter-spacing: 1px;
  color: #9aadb3;
}

.quote-cap {
  position: absolute;
  right: 18px;
  bottom: 14px;
  opacity: 0.28;
  color: #b38c59;
}

@media (max-width: 900px) {
  .exam-board {
    grid-template-columns: 150px minmax(0, 1fr);
  }
  .board-stats {
    grid-column: 1 / -1;
    justify-content: flex-start;
    padding: 12px 0 0;
    border-top: 1px dashed rgba(48, 112, 131, 0.18);
    border-left: 0;
  }
}

@media (max-width: 640px) {
  .exam-board {
    grid-template-columns: 1fr;
    gap: 16px;
    padding: 18px;
  }
  .exam-seal {
    width: 150px;
    min-height: 130px;
    transform: rotate(-1deg);
  }
  .exam-seal strong {
    font-size: 38px;
  }
  .board-copy h2 {
    font-size: 23px;
  }
  .board-stats {
    justify-content: space-around;
    gap: 8px;
    padding-top: 14px;
  }
  .board-stats div {
    min-width: 0;
    flex: 1;
  }
  .progress-toolbar {
    align-items: flex-start;
    flex-direction: column;
    gap: 8px;
  }
  .toolbar-note {
    font-size: 9.5px;
  }
  .progress-feed {
    padding-left: 0;
    gap: 10px;
  }
  .progress-feed::before {
    display: none;
  }
  .date-col {
    position: static;
    width: auto;
    flex-direction: row;
    align-items: baseline;
    gap: 7px;
    margin: 0 0 5px 4px;
  }
  .date-col strong {
    font-size: 17px;
  }
  .date-col span {
    margin: 0;
    font-size: 9px;
  }
  .progress-row::before {
    display: none;
  }
  .progress-card {
    padding: 15px 15px 14px;
    border-left-width: 2px;
  }
  .card-head {
    gap: 8px;
  }
  .card-title h2 {
    font-size: 15.5px;
  }
  .entry-status {
    padding: 3px 7px;
    font-size: 8.5px;
  }
  .entry-note {
    font-size: 12px;
  }
  .card-foot {
    font-size: 9px;
  }
  .progress-quote p {
    font-size: 14px;
  }
  .progress-quote p br {
    display: none;
  }
  :global(.float-tools) {
    display: none !important;
  }
}

@media (max-width: 380px) {
  .board-stats strong {
    font-size: 25px;
  }
  .filter-chips button {
    padding: 5px 9px;
  }
}
</style>
