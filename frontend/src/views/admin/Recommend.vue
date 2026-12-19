<template>
  <div>
    <div class="admin-page-head">
      <div>
        <h2>推荐运营</h2>
        <div class="sub">查看推荐在线效果，配置各阶段召回权重与通用参数，管理配置版本、离线评测与推荐任务</div>
      </div>
      <div class="filter-bar">
        <div class="field">
          <span class="label">统计区间</span>
          <input v-model="range.from" class="input input--sm" type="date" style="width:148px" />
          <span class="text-muted">至</span>
          <input v-model="range.to" class="input input--sm" type="date" style="width:148px" />
        </div>
        <button class="btn btn-primary btn-sm" type="button" :disabled="loadingDash" @click="loadDashboard">
          <Icon name="refresh" :size="15" :cls="loadingDash ? 'spin' : ''" />查询
        </button>
      </div>
    </div>

    <div v-if="dashError" class="alert alert--danger mb-16">
      <Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ dashError }}</div><button class="link-btn" type="button" @click="loadDashboard">重试</button>
    </div>

    <template v-if="dash">
      <div class="rec-top">
        <div class="kpi-mini"><span><Icon name="layers" :size="13" />当前生效版本</span><b>v{{ dash.overview.activeConfigVersion }}<small>发布后立即生效</small></b></div>
        <div class="kpi-mini"><span><Icon name="eye" :size="13" />已曝光数（可见）</span><b>{{ fmtNumber(dash.overview.exposureCount) }}<small>点击曝光 {{ fmtNumber(dash.overview.clickCount) }}</small></b></div>
        <div class="kpi-mini"><span><Icon name="target" :size="13" />平均点击率 CTR</span><b>{{ fmtPercent(dash.overview.ctr) }}<small>曝光下单转化 {{ fmtPercent(dash.overview.exposureOrderCvr) }}</small></b></div>
        <div class="kpi-mini"><span><Icon name="pie-chart" :size="13" />推荐覆盖率</span><b>{{ fmtPercent(dash.overview.coverage) }}<small>多样性 {{ fmtRate(dash.overview.diversity) }}</small></b></div>
      </div>
    </template>
    <div v-else-if="loadingDash" class="rec-top">
      <div v-for="i in 4" :key="i" class="kpi-mini"><div class="skeleton skeleton--text" style="width:50%"></div><div class="skeleton skeleton--text" style="width:70%;margin-top:6px"></div></div>
    </div>

    <div class="rec-dash-grid">
      <div>
        <section class="panel mb-16">
          <div class="panel__head">
            <h3><Icon name="activity" :size="17" /> 推荐效果明细</h3>
            <span v-if="dash" class="text-xs text-muted">
              {{ dash.range.from }} ~ {{ dash.range.to }} · 归因订单 {{ dash.overview.attributedOrders }} 单 · 点击下单转化 {{ fmtPercent(dash.overview.clickOrderCvr) }}
            </span>
          </div>
          <div class="panel__body">
            <template v-if="dash">
              <div class="table-scroll">
                <table class="table">
                  <thead><tr><th>推荐场景</th><th class="col-num">已曝光数</th><th class="col-num">点击率 CTR</th><th class="col-num">曝光下单转化率</th><th class="col-num">点击下单转化率</th></tr></thead>
                  <tbody>
                    <tr v-for="s in dash.byScene" :key="s.scene">
                      <td><span class="cell-main">{{ sceneLabel(s.scene) }}</span><div class="cell-sub mono">{{ s.scene }}</div></td>
                      <td class="col-num">{{ fmtNumber(s.exposureCount) }}</td>
                      <td class="col-num">{{ fmtPercent(s.ctr) }}</td>
                      <td class="col-num">{{ fmtPercent(s.exposureOrderCvr) }}</td>
                      <td class="col-num">{{ fmtPercent(s.clickOrderCvr) }}</td>
                    </tr>
                    <tr v-if="!dash.byScene.length"><td colspan="5"><div class="empty" style="padding:26px"><p>区间内暂无推荐曝光数据</p></div></td></tr>
                  </tbody>
                </table>
              </div>
              <div v-if="hasExposureTrend" class="mt-16">
                <div class="text-xs text-muted mb-8">每日已曝光数趋势（柱高 = 已曝光数，悬停查看 CTR 与归因订单）</div>
                <div class="chart-bars" style="height:152px">
                  <div v-for="d in dash.trend" :key="d.date" class="chart-bar-col" :title="`${d.date}：已曝光 ${d.exposureCount} · CTR ${fmtPercent(d.ctr)} · 归因订单 ${d.attributedOrders}`">
                    <div class="chart-bar" :style="{ height: Math.max(3, Math.round(Number(d.exposureCount) / maxExposure * 96)) + 'px' }"></div>
                    <span class="chart-bar__label">{{ d.date.slice(5) }}</span>
                  </div>
                </div>
              </div>
              <div class="hint mt-12">口径：已曝光数为 viewed_at 非空的曝光；点击率 = 点击曝光数 / 已曝光数；转化率按曝光队列归因到统计区间内支付订单；分母为 0 的比率显示 —；可售商品 {{ dash.overview.sellableProductCount }} 个。</div>
            </template>
            <div v-else class="text-muted text-sm">加载中…</div>
          </div>
        </section>

        <section class="panel mb-16">
          <div class="panel__head">
            <h3><Icon name="sliders" :size="17" /> 场景权重与通用参数</h3>
            <div class="pill-tabs">
              <button v-for="s in STAGES" :key="s.key" class="pill-tab" :class="{ 'is-active': activeStage === s.key }" type="button" @click="activeStage = s.key">
                <Icon :name="s.icon" :size="14" />{{ s.name }}
              </button>
            </div>
          </div>
          <div class="panel__body">
            <div v-if="configErrors.length" class="alert alert--danger mb-16">
              <Icon name="alert-circle" :size="18" />
              <div class="flex-1">
                <div class="fw-600">配置校验未通过，请修正后再发布</div>
                <div v-for="(e, i) in configErrors" :key="i" class="text-xs" style="margin-top:2px">{{ e }}</div>
              </div>
            </div>
            <div class="weight-grid">
              <div v-for="s in STAGES" :key="s.key" class="weight-card" :class="{ 'weight-card--active': activeStage === s.key }" style="cursor:pointer" @click="activeStage = s.key">
                <div class="weight-card__head">
                  <b><Icon :name="s.icon" :size="14" />{{ s.name }}</b>
                  <span class="sum" :class="{ 'is-bad': !stageValid(s.key) }">{{ stageSumText(s.key) }}</span>
                </div>
                <div class="caption" style="margin:-4px 0 10px">{{ s.desc }} <span class="mono">{{ s.key }}</span></div>
                <div v-for="c in CHANNELS" :key="c.key" class="w-row">
                  <span class="w-label"><i class="w-dot" :style="{ background: c.color }"></i>{{ c.label }}</span>
                  <input v-model.number="editor.stageWeights[s.key][c.key]" type="number" min="0" max="100" step="1" :aria-label="s.name + ' ' + c.label + '权重'" />
                  <span class="num" style="text-align:right;color:var(--ink-400)">%</span>
                </div>
                <div class="note mt-8" style="font-family:var(--font-mono);font-size:10.5px">itemcf · content · preference · hot（每阶段四项之和须为 100%）</div>
              </div>
            </div>

            <div class="config-section" style="margin-top:18px">
              <div class="config-section__title"><Icon name="zap" :size="15" />行为权重（衰减前的基础分，范围 0.1 - 20）</div>
              <div class="config-inline">
                <div v-for="b in BEHAVIORS" :key="b.key" class="field">
                  <label class="label">{{ b.label }}（{{ b.key }}）</label>
                  <input v-model.number="editor.behaviorWeights[b.key]" class="input" type="number" min="0.1" max="20" step="0.1" />
                </div>
              </div>
            </div>

            <div class="config-section">
              <div class="config-section__title"><Icon name="users" :size="15" />阶段划分与时效</div>
              <div class="config-inline">
                <div class="field"><label class="label">行为半衰期（天）</label><input v-model.number="editor.params.halfLifeDays" class="input" type="number" min="1" max="180" step="1" /></div>
                <div class="field"><label class="label">稀疏阈值 sparseMax</label><input v-model.number="editor.params.sparseMax" class="input" type="number" min="0" max="99" step="1" /></div>
                <div class="field"><label class="label">成熟阈值 matureMin</label><input v-model.number="editor.params.matureMin" class="input" type="number" min="1" max="100" step="1" /></div>
                <div class="field"><label class="label">阶段判定说明</label><div class="hint" style="line-height:1.5;padding-top:6px">有效行为 ≤ sparseMax 为冷启动；≥ matureMin 为成熟；其余为稀疏（matureMin = sparseMax + 1）</div></div>
              </div>
            </div>

            <div class="config-section">
              <div class="config-section__title"><Icon name="ban" :size="15" />过滤规则</div>
              <div class="config-inline">
                <div class="field"><label class="label">已购商品过滤天数</label><input v-model.number="editor.params.suppress.purchasedDays" class="input" type="number" min="1" max="365" step="1" /></div>
                <div class="field"><label class="label">点踩商品过滤天数</label><input v-model.number="editor.params.suppress.dislikedDays" class="input" type="number" min="1" max="365" step="1" /></div>
              </div>
            </div>

            <div class="config-section">
              <div class="config-section__title"><Icon name="layers" :size="15" />多样性与探索</div>
              <div class="config-inline">
                <div class="field"><label class="label">单分类占比上限 (0, 1]</label><input v-model.number="editor.params.diversity.maxPerCategoryRatio" class="input" type="number" min="0.05" max="1" step="0.05" /></div>
                <div class="field"><label class="label">同分类最大连续数</label><input v-model.number="editor.params.diversity.maxConsecutiveSameCategory" class="input" type="number" min="1" max="10" step="1" /></div>
                <div class="field"><label class="label">探索位比例 [0, 0.5]</label><input v-model.number="editor.params.exploration.ratio" class="input" type="number" min="0" max="0.5" step="0.01" /></div>
                <div class="field"><label class="label">新品天数（天）</label><input v-model.number="editor.params.exploration.newProductDays" class="input" type="number" min="1" max="90" step="1" /></div>
                <div class="field"><label class="label">探索位最小页面容量</label><input v-model.number="editor.params.exploration.minPageSize" class="input" type="number" min="1" max="20" step="1" /></div>
              </div>
            </div>

            <div class="config-section">
              <div class="config-section__title"><Icon name="share" :size="15" />相似度参数</div>
              <div class="config-inline">
                <div class="field"><label class="label">相似度 TopK（10-200）</label><input v-model.number="editor.params.similarity.topK" class="input" type="number" min="10" max="200" step="1" /></div>
                <div class="field"><label class="label">最小共现次数（1-20）</label><input v-model.number="editor.params.similarity.minCooccur" class="input" type="number" min="1" max="20" step="1" /></div>
                <div class="field"><label class="label">收缩系数 shrinkage</label><input v-model.number="editor.params.similarity.shrinkage" class="input" type="number" min="0.01" max="100" step="0.1" /></div>
                <div class="field"><label class="label">ItemCF 权重（%）</label><input v-model.number="editor.params.similarity.itemcfWeight" class="input" type="number" min="0" max="100" step="5" /></div>
                <div class="field"><label class="label">内容相似权重（%）</label><input v-model.number="editor.params.similarity.contentWeight" class="input" type="number" min="0" max="100" step="5" /></div>
                <div class="field"><label class="label">权重校验</label><div class="hint" style="padding-top:6px">两者之和须为 100%，当前 {{ round2(Number(editor.params.similarity.itemcfWeight || 0) + Number(editor.params.similarity.contentWeight || 0)) }}%</div></div>
              </div>
            </div>

            <div class="alert alert--brand mt-16">
              <Icon name="info" :size="17" />
              <div>每个阶段的四个通道权重之和必须等于 100%；发布后生成新的 <b>ACTIVE</b> 版本并立即对用户端生效，旧版本自动转为历史版本并支持回滚。当前正在编辑：<b>{{ activeStageMeta.name }}</b>（<span class="mono">{{ activeStageMeta.key }}</span>）。</div>
            </div>
          </div>
          <div class="panel__foot" style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap">
            <span class="note">
              <Icon name="clock" :size="13" />
              当前编辑载入自 {{ editorSource ? 'v' + editorSource : '默认参数' }} · 最新生效版本 {{ activeConfig ? 'v' + activeConfig.versionNo + '（' + fmtDate(activeConfig.activatedAt) + '）' : '尚未加载' }}
            </span>
            <div class="flex gap-8 flex-wrap">
              <button class="btn btn-ghost btn-sm" type="button" :disabled="!configs.length" @click="resetEditorFromActive"><Icon name="rotate-ccw" :size="15" />恢复当前生效版本参数</button>
              <button class="btn btn-primary btn-sm" type="button" :disabled="publishing" @click="publishConfig">
                <Icon :name="publishing ? 'loader' : 'upload'" :size="15" :cls="publishing ? 'spin' : ''" />发布新版本
              </button>
            </div>
          </div>
        </section>

        <section class="panel">
          <div class="panel__head">
            <h3><Icon name="bar-chart" :size="17" /> 离线评测报告</h3>
            <div class="flex gap-8 items-center flex-wrap">
              <input v-model.trim="evalFilters.batchId" class="input input--sm" style="width:168px" placeholder="批次 ID" @keyup.enter="searchEval" />
              <select v-model="evalFilters.algorithm" class="select select--sm" style="width:150px" @change="searchEval">
                <option value="">全部算法</option>
                <option v-for="a in ALGORITHMS" :key="a" :value="a">{{ a }}</option>
              </select>
              <button class="btn btn-primary btn-sm" type="button" @click="searchEval"><Icon name="search" :size="14" />筛选</button>
              <button class="btn btn-ghost btn-sm" type="button" @click="resetEval">重置</button>
            </div>
          </div>
          <div v-if="evalError" class="alert alert--danger" style="margin:12px 18px 0"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ evalError }}</div><button class="link-btn" type="button" @click="loadEval">重试</button></div>
          <div class="table-scroll">
            <table class="table">
              <thead>
                <tr><th>批次</th><th>算法</th><th class="col-num">K</th><th class="col-num">Precision@K</th><th class="col-num">Recall@K</th><th class="col-num">NDCG@K</th><th class="col-num">Coverage</th><th class="col-num">Diversity</th><th class="col-num">样本用户</th><th>评测窗口</th><th>生成时间</th></tr>
              </thead>
              <tbody>
                <tr v-if="loadingEval"><td colspan="11" class="text-center text-muted" style="padding:28px">加载中…</td></tr>
                <tr v-else-if="!evalList.length"><td colspan="11"><div class="empty" style="padding:30px"><p>暂无评测报告，可在右侧触发「离线评测」任务，或调整筛选条件</p></div></td></tr>
                <template v-else>
                  <tr v-for="r in evalList" :key="r.id">
                    <td><span class="mono" style="font-size:11.5px">{{ r.batchId }}</span></td>
                    <td><span class="badge badge--sm" :class="algoBadge(r.algorithm)">{{ r.algorithm }}</span></td>
                    <td class="col-num">{{ r.k }}</td>
                    <td class="col-num">{{ fmtRate(r.precisionAtK, 4) }}</td>
                    <td class="col-num">{{ fmtRate(r.recallAtK, 4) }}</td>
                    <td class="col-num fw-600">{{ fmtRate(r.ndcgAtK, 4) }}</td>
                    <td class="col-num">{{ fmtRate(r.coverage, 4) }}</td>
                    <td class="col-num">{{ fmtRate(r.diversity, 4) }}</td>
                    <td class="col-num">{{ r.sampleUsers }}</td>
                    <td class="text-xs">{{ fmtDate(r.datasetStart, false) }} ~ {{ fmtDate(r.datasetEnd, false) }}</td>
                    <td class="text-xs">{{ fmtDate(r.createdAt) }}</td>
                  </tr>
                </template>
              </tbody>
            </table>
          </div>
          <div class="panel__body" style="padding-top:8px">
            <Pagination :page="evalPage" :size="evalSize" :total="evalTotal" @change="p => { evalPage = p; loadEval() }" />
          </div>
        </section>
      </div>

      <div>
        <section class="panel mb-16">
          <div class="panel__head"><h3><Icon name="layers" :size="17" /> 配置版本</h3><span class="caption">共 {{ configTotal }} 个版本</span></div>
          <div class="panel__body" style="padding-top:4px;padding-bottom:6px">
            <div v-if="loadingConfigs && !configs.length" class="text-sm text-muted" style="padding:16px 0">加载中…</div>
            <div v-else-if="!configs.length" class="note" style="padding:16px 0">暂无配置版本记录</div>
            <template v-else>
              <div v-for="c in configs" :key="c.id" class="version-item" :class="{ 'is-active': c.status === 'ACTIVE' }">
                <span class="version-item__v"><small>V</small><b>{{ c.versionNo }}</b></span>
                <div class="version-item__body">
                  <div class="version-item__title">{{ c.status === 'ACTIVE' ? '当前生效配置' : '历史配置' }}</div>
                  <div class="version-item__meta">创建 {{ fmtDate(c.createdAt) }}<span v-if="c.activatedAt"> · 生效 {{ fmtDate(c.activatedAt) }}</span></div>
                </div>
                <span v-if="c.status === 'ACTIVE'" class="badge badge--green badge--sm"><span class="dot"></span>生效中</span>
                <template v-else>
                  <button class="btn btn-ghost btn-sm" type="button" @click="loadConfigIntoEditor(c)">载入</button>
                  <button class="btn btn-outline btn-sm" type="button" @click="rollbackTarget = c"><Icon name="rotate-ccw" :size="14" />回滚</button>
                </template>
              </div>
            </template>
          </div>
          <div v-if="configTotal > configSize" class="panel__body" style="padding-top:0">
            <Pagination :page="configPage" :size="configSize" :total="configTotal" @change="p => { configPage = p; loadConfigs(false) }" />
          </div>
        </section>

        <section class="panel mb-16">
          <div class="panel__head">
            <h3><Icon name="zap" :size="17" /> 推荐任务</h3>
            <RouterLink class="link-btn" to="/admin/jobs">任务中心<Icon name="arrow-right" :size="14" /></RouterLink>
          </div>
          <div class="panel__body">
            <div class="job-trigger-grid">
              <button v-for="j in REC_JOBS" :key="j.type" class="job-trigger" type="button" :disabled="triggering === j.type" @click="triggerJob(j.type)">
                <span class="job-trigger__ic"><Icon :name="triggering === j.type ? 'loader' : j.icon" :size="17" :cls="triggering === j.type ? 'spin' : ''" /></span>
                <div class="grow"><b>{{ j.label }}</b><span>{{ j.type }}</span></div>
                <Icon name="play" :size="15" cls="go" />
              </button>
            </div>
            <div class="hint mt-12">任务异步执行，同一类型同一时刻只允许一个运行中任务；重复触发会提示冲突。触发后可前往任务中心查看结果与错误信息。</div>
            <div v-if="lastJob" class="alert alert--success mt-12" style="padding:10px 12px">
              <Icon name="check-circle" :size="16" />
              <div class="flex-1 text-sm">已提交 {{ lastJob.jobType }} 任务（任务 ID {{ lastJob.jobId }}）<RouterLink class="link-btn" to="/admin/jobs" style="margin-left:6px">查看任务进度<Icon name="arrow-right" :size="13" /></RouterLink></div>
            </div>
          </div>
        </section>

        <section class="panel">
          <div class="panel__head">
            <h3><Icon name="trend-up" :size="17" /> 最新批次评测对比</h3>
            <span v-if="latestBatch" class="text-xs text-muted mono">{{ latestBatch.batchId }}</span>
          </div>
          <div class="panel__body">
            <template v-if="latestBatchRows.length">
              <div class="eval-bars">
                <div v-for="b in latestBatchRows" :key="b.algorithm" class="eval-bar-row" :title="`${b.algorithm}：Precision@${b.k} ${fmtRate(b.precisionAtK, 4)} · Recall@${b.k} ${fmtRate(b.recallAtK, 4)} · NDCG@${b.k} ${fmtRate(b.ndcgAtK, 4)} · Coverage ${fmtRate(b.coverage, 4)}`">
                  <span class="name"><i :style="{ background: b.color }"></i>{{ b.algorithm }}</span>
                  <div class="track"><i :style="{ width: b.width + '%', background: b.color }"></i></div>
                  <span class="val">{{ fmtRate(b.ndcgAtK, 3) }}</span>
                </div>
              </div>
              <div class="note mt-12">柱长按 NDCG@{{ latestBatch.k }} 归一化，悬停查看 Precision / Recall / Coverage；样本用户 {{ latestBatch.sampleUsers }} 人。</div>
              <button class="btn btn-soft btn-sm btn-block mt-12" type="button" :disabled="triggering === 'REC_EVAL'" @click="triggerJob('REC_EVAL')">
                <Icon :name="triggering === 'REC_EVAL' ? 'loader' : 'refresh'" :size="15" :cls="triggering === 'REC_EVAL' ? 'spin' : ''" />触发离线评测任务
              </button>
            </template>
            <div v-else class="note">暂无评测报告。点击上方「离线评测」任务可生成 POPULAR / ITEMCF / CONTENT / HYBRID / HYBRID_RERANK 五种算法的对比报告。</div>
          </div>
        </section>
      </div>
    </div>

    <Modal :open="!!rollbackTarget" title="回滚推荐配置" :sub="rollbackTarget ? '将 v' + rollbackTarget.versionNo + ' 的参数复制为新的生效版本' : ''" @close="rollbackTarget = null">
      <p class="text-sm" style="line-height:1.8">回滚不会修改历史版本，而是把 <b>v{{ rollbackTarget?.versionNo }}</b> 的阶段权重、行为权重与通用参数复制生成一个全新的 <b>ACTIVE</b> 版本（版本号 = 当前最大版本 + 1）；当前生效版本转为历史版本并保留可查。确认后立即对后续推荐请求生效。</p>
      <template #foot>
        <button class="btn btn-ghost" type="button" @click="rollbackTarget = null">取消</button>
        <button class="btn btn-primary" type="button" :disabled="rollingBack" @click="confirmRollback"><Icon v-if="rollingBack" name="loader" :size="16" cls="spin" />确认回滚</button>
      </template>
    </Modal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { fmtDate, fmtNumber, fmtPercent, fmtRate } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const STAGES = [
  { key: 'COLD', name: '冷启动', icon: 'sparkles', desc: '行为极少，以偏好匹配与时效热度为主' },
  { key: 'SPARSE', name: '稀疏阶段', icon: 'layers', desc: '少量行为，协同、内容、偏好与热度均衡' },
  { key: 'MATURE', name: '成熟阶段', icon: 'target', desc: '行为充分，以协同与内容相似为主' }
]
const CHANNELS = [
  { key: 'itemcf', label: '物品协同', color: '#14A89E' },
  { key: 'content', label: '内容相似', color: '#3494E6' },
  { key: 'preference', label: '偏好匹配', color: '#F5A623' },
  { key: 'hot', label: '时效热度', color: '#EC4C6F' }
]
const BEHAVIORS = [
  { key: 'CLICK', label: '点击' },
  { key: 'VIEW', label: '浏览' },
  { key: 'FAVORITE', label: '收藏' },
  { key: 'CART', label: '加购' },
  { key: 'PURCHASE', label: '下单' },
  { key: 'REVIEW', label: '评价' }
]
const ALGORITHMS = ['POPULAR', 'ITEMCF', 'CONTENT', 'HYBRID', 'HYBRID_RERANK']
const ALGO_COLORS = { POPULAR: '#9AA7B2', ITEMCF: '#14A89E', CONTENT: '#3494E6', HYBRID: '#7C6CF0', HYBRID_RERANK: '#F5A623' }
const REC_JOBS = [
  { type: 'REC_STAT', label: '时效热度统计', icon: 'flame' },
  { type: 'REC_SIMILARITY', label: '物品相似度计算', icon: 'share' },
  { type: 'REC_PROFILE_FULL', label: '全量用户画像', icon: 'users' },
  { type: 'REC_EVAL', label: '离线评测', icon: 'bar-chart' }
]
const SCENE_LABELS = { HOME_FEED: '首页推荐流', PRODUCT_SIMILAR: '商品详情相似推荐', CART_RELATED: '购物车关联推荐', AI_CHAT: 'AI 客服对话推荐' }
const sceneLabel = s => SCENE_LABELS[s] || s
const algoBadge = a => ({ POPULAR: 'badge--gray', ITEMCF: 'badge--brand', CONTENT: 'badge--sky', HYBRID: 'badge--outline', HYBRID_RERANK: 'badge--yellow' }[a] || 'badge--outline')

const round2 = v => Math.round(Number(v) * 100) / 100
const round4 = v => Math.round(Number(v) * 10000) / 10000
const isNum = v => v !== '' && v !== null && v !== undefined && Number.isFinite(Number(v))
const intIn = (v, lo, hi) => isNum(v) && Number.isInteger(Number(v)) && Number(v) >= lo && Number(v) <= hi

const fmtD = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
const today = new Date()
const range = reactive({ from: fmtD(new Date(today.getTime() - 6 * 86400000)), to: fmtD(today) })

const dash = ref(null)
const loadingDash = ref(false)
const dashError = ref('')
const maxExposure = computed(() => dash.value ? Math.max(1, ...dash.value.trend.map(d => Number(d.exposureCount) || 0)) : 1)
const hasExposureTrend = computed(() => !!dash.value && dash.value.trend.some(d => Number(d.exposureCount) > 0))

async function loadDashboard() {
  dashError.value = ''
  if (!range.from || !range.to) { dashError.value = '请选择完整的起止日期'; return }
  loadingDash.value = true
  try {
    dash.value = await http.get('/admin/rec/dashboard', { params: { from: range.from, to: range.to } })
  } catch (e) { dashError.value = e.message || '推荐指标加载失败' } finally { loadingDash.value = false }
}

const activeStage = ref('SPARSE')
const activeStageMeta = computed(() => STAGES.find(s => s.key === activeStage.value) || STAGES[0])

function defaultEditor() {
  return {
    stageWeights: {
      COLD: { itemcf: 0, content: 0, preference: 55, hot: 45 },
      SPARSE: { itemcf: 25, content: 20, preference: 30, hot: 25 },
      MATURE: { itemcf: 40, content: 25, preference: 20, hot: 15 }
    },
    behaviorWeights: { CLICK: 1, VIEW: 1.5, FAVORITE: 3, CART: 4, PURCHASE: 6, REVIEW: 4 },
    params: {
      halfLifeDays: 30, sparseMax: 9, matureMin: 10,
      suppress: { purchasedDays: 30, dislikedDays: 30 },
      diversity: { maxPerCategoryRatio: 0.4, maxConsecutiveSameCategory: 2 },
      exploration: { ratio: 0.1, newProductDays: 14, minPageSize: 8 },
      similarity: { topK: 50, minCooccur: 2, shrinkage: 1, itemcfWeight: 60, contentWeight: 40 }
    }
  }
}
const editor = reactive(defaultEditor())
const editorSource = ref(null)
const configErrors = ref([])

function fillEditor(cfg) {
  if (!cfg) return
  const d = defaultEditor()
  for (const s of STAGES) {
    for (const c of CHANNELS) {
      const v = cfg.stageWeights?.[s.key]?.[c.key]
      editor.stageWeights[s.key][c.key] = v === undefined ? d.stageWeights[s.key][c.key] : round2(Number(v) * 100)
    }
  }
  for (const b of BEHAVIORS) {
    const v = cfg.behaviorWeights?.[b.key]
    editor.behaviorWeights[b.key] = v === undefined ? d.behaviorWeights[b.key] : Number(v)
  }
  const p = cfg.params || {}
  const dp = d.params
  editor.params.halfLifeDays = p.halfLifeDays ?? dp.halfLifeDays
  editor.params.sparseMax = p.sparseMax ?? dp.sparseMax
  editor.params.matureMin = p.matureMin ?? dp.matureMin
  editor.params.suppress.purchasedDays = p.suppress?.purchasedDays ?? dp.suppress.purchasedDays
  editor.params.suppress.dislikedDays = p.suppress?.dislikedDays ?? dp.suppress.dislikedDays
  editor.params.diversity.maxPerCategoryRatio = p.diversity?.maxPerCategoryRatio ?? dp.diversity.maxPerCategoryRatio
  editor.params.diversity.maxConsecutiveSameCategory = p.diversity?.maxConsecutiveSameCategory ?? dp.diversity.maxConsecutiveSameCategory
  editor.params.exploration.ratio = p.exploration?.ratio ?? dp.exploration.ratio
  editor.params.exploration.newProductDays = p.exploration?.newProductDays ?? dp.exploration.newProductDays
  editor.params.exploration.minPageSize = p.exploration?.minPageSize ?? dp.exploration.minPageSize
  editor.params.similarity.topK = p.similarity?.topK ?? dp.similarity.topK
  editor.params.similarity.minCooccur = p.similarity?.minCooccur ?? dp.similarity.minCooccur
  editor.params.similarity.shrinkage = p.similarity?.shrinkage ?? dp.similarity.shrinkage
  editor.params.similarity.itemcfWeight = p.similarity?.itemcfWeight === undefined ? dp.similarity.itemcfWeight : round2(Number(p.similarity.itemcfWeight) * 100)
  editor.params.similarity.contentWeight = p.similarity?.contentWeight === undefined ? dp.similarity.contentWeight : round2(Number(p.similarity.contentWeight) * 100)
  editorSource.value = cfg.versionNo
  configErrors.value = []
}

function stageSum(key) {
  return CHANNELS.reduce((sum, c) => sum + Number(editor.stageWeights[key][c.key] || 0), 0)
}
function stageValid(key) {
  const vals = CHANNELS.map(c => editor.stageWeights[key][c.key])
  return vals.every(v => isNum(v) && Number(v) >= 0) && Math.abs(stageSum(key) - 100) < 0.01
}
function stageSumText(key) {
  return stageValid(key) ? '合计 100' : `合计 ${round2(stageSum(key))} ≠ 100`
}

const configs = ref([])
const configTotal = ref(0)
const configPage = ref(1)
const configSize = 6
const loadingConfigs = ref(false)
const activeConfig = computed(() => configs.value.find(c => c.status === 'ACTIVE') || null)

async function loadConfigs(fill = false) {
  loadingConfigs.value = true
  try {
    const data = await http.get('/admin/rec/configs', { params: { page: configPage.value, size: configSize } })
    configs.value = data.list || []
    configTotal.value = data.total || 0
    if (fill && configs.value.length) fillEditor(configs.value[0])
  } catch (e) { toastError(e, '推荐配置加载失败') } finally { loadingConfigs.value = false }
}
function loadConfigIntoEditor(c) {
  const latest = configs.value[0]
  const target = latest && latest.versionNo === c.versionNo ? latest : c
  fillEditor(target)
  toast(`已载入 v${c.versionNo} 的参数到编辑区，修改后点击「发布新版本」才会生效`, 'info', 3200)
}
function resetEditorFromActive() {
  const cfg = activeConfig.value || configs.value[0]
  if (!cfg) { toast('暂无可恢复的配置版本', 'warn'); return }
  fillEditor(cfg)
  toast(`已恢复为当前生效版本 v${cfg.versionNo} 的参数`, 'info')
}

function validateEditor() {
  const errs = []
  for (const s of STAGES) {
    const vals = CHANNELS.map(c => editor.stageWeights[s.key][c.key])
    if (vals.some(v => !isNum(v) || Number(v) < 0)) errs.push(`${s.name}：四个通道权重必须为不小于 0 的数字`)
    else if (Math.abs(stageSum(s.key) - 100) > 0.01) errs.push(`${s.name}：四个通道权重之和必须为 100%（当前 ${round2(stageSum(s.key))}%）`)
  }
  for (const b of BEHAVIORS) {
    const v = editor.behaviorWeights[b.key]
    if (!isNum(v) || Number(v) < 0.1 || Number(v) > 20) errs.push(`行为权重 ${b.key}（${b.label}）必须位于 [0.1, 20]`)
  }
  const p = editor.params
  if (!intIn(p.halfLifeDays, 1, 180)) errs.push('行为半衰期 halfLifeDays 必须为 1-180 的整数')
  if (!intIn(p.sparseMax, 0, 99)) errs.push('稀疏阈值 sparseMax 必须为 0-99 的整数')
  if (!intIn(p.matureMin, 1, 100) || (intIn(p.sparseMax, 0, 99) && Number(p.matureMin) !== Number(p.sparseMax) + 1)) errs.push('成熟阈值 matureMin 必须为整数且等于 sparseMax + 1')
  if (!intIn(p.suppress.purchasedDays, 1, 365)) errs.push('已购商品过滤天数必须为 1-365 的整数')
  if (!intIn(p.suppress.dislikedDays, 1, 365)) errs.push('点踩商品过滤天数必须为 1-365 的整数')
  if (!isNum(p.diversity.maxPerCategoryRatio) || Number(p.diversity.maxPerCategoryRatio) <= 0 || Number(p.diversity.maxPerCategoryRatio) > 1) errs.push('单分类占比上限 maxPerCategoryRatio 必须位于 (0, 1]')
  if (!intIn(p.diversity.maxConsecutiveSameCategory, 1, 10)) errs.push('同分类最大连续数必须为 1-10 的整数')
  if (!isNum(p.exploration.ratio) || Number(p.exploration.ratio) < 0 || Number(p.exploration.ratio) > 0.5) errs.push('探索位比例必须位于 [0, 0.5]')
  if (!intIn(p.exploration.newProductDays, 1, 90)) errs.push('新品天数必须为 1-90 的整数')
  if (!intIn(p.exploration.minPageSize, 1, 20)) errs.push('探索位最小页面容量必须为 1-20 的整数')
  if (!intIn(p.similarity.topK, 10, 200)) errs.push('相似度 TopK 必须为 10-200 的整数')
  if (!intIn(p.similarity.minCooccur, 1, 20)) errs.push('最小共现次数必须为 1-20 的整数')
  if (!isNum(p.similarity.shrinkage) || Number(p.similarity.shrinkage) < 0.01 || Number(p.similarity.shrinkage) > 100) errs.push('收缩系数 shrinkage 必须位于 [0.01, 100]')
  const iw = p.similarity.itemcfWeight
  const cw = p.similarity.contentWeight
  if (!isNum(iw) || !isNum(cw) || Number(iw) < 0 || Number(cw) < 0) errs.push('相似度通道权重必须为不小于 0 的数字')
  else if (Math.abs(Number(iw) + Number(cw) - 100) > 0.01) errs.push('ItemCF 权重与内容相似权重之和必须为 100%')
  return errs
}

function buildPayload() {
  const stageWeights = {}
  for (const s of STAGES) {
    stageWeights[s.key] = {}
    for (const c of CHANNELS) stageWeights[s.key][c.key] = round4(Number(editor.stageWeights[s.key][c.key]) / 100)
  }
  const behaviorWeights = {}
  for (const b of BEHAVIORS) behaviorWeights[b.key] = Number(editor.behaviorWeights[b.key])
  const p = editor.params
  return {
    stageWeights,
    behaviorWeights,
    params: {
      halfLifeDays: Number(p.halfLifeDays),
      sparseMax: Number(p.sparseMax),
      matureMin: Number(p.matureMin),
      suppress: { purchasedDays: Number(p.suppress.purchasedDays), dislikedDays: Number(p.suppress.dislikedDays) },
      diversity: { maxPerCategoryRatio: Number(p.diversity.maxPerCategoryRatio), maxConsecutiveSameCategory: Number(p.diversity.maxConsecutiveSameCategory) },
      exploration: { ratio: Number(p.exploration.ratio), newProductDays: Number(p.exploration.newProductDays), minPageSize: Number(p.exploration.minPageSize) },
      similarity: {
        topK: Number(p.similarity.topK),
        minCooccur: Number(p.similarity.minCooccur),
        shrinkage: Number(p.similarity.shrinkage),
        itemcfWeight: round4(Number(p.similarity.itemcfWeight) / 100),
        contentWeight: round4(Number(p.similarity.contentWeight) / 100)
      }
    }
  }
}

const publishing = ref(false)
async function publishConfig() {
  const errs = validateEditor()
  configErrors.value = errs
  if (errs.length) {
    toast(errs[0], 'warn', 3600)
    return
  }
  publishing.value = true
  try {
    const res = await http.post('/admin/rec/configs', buildPayload())
    toast(`已发布并生效 v${res.versionNo}，后续推荐请求将使用新配置`, 'success', 3200)
    configPage.value = 1
    await Promise.all([loadConfigs(true), loadDashboard()])
  } catch (e) { toastError(e, '配置发布失败') } finally { publishing.value = false }
}

const rollbackTarget = ref(null)
const rollingBack = ref(false)
async function confirmRollback() {
  const target = rollbackTarget.value
  if (!target) return
  rollingBack.value = true
  try {
    const res = await http.post(`/admin/rec/configs/${target.id}/rollback`)
    toast(`已基于 v${target.versionNo} 生成并生效新版本 v${res.versionNo}`, 'success', 3200)
    rollbackTarget.value = null
    configPage.value = 1
    await Promise.all([loadConfigs(true), loadDashboard()])
  } catch (e) { toastError(e, '回滚失败') } finally { rollingBack.value = false }
}

const evalFilters = reactive({ batchId: '', algorithm: '' })
const evalList = ref([])
const evalTotal = ref(0)
const evalPage = ref(1)
const evalSize = 8
const loadingEval = ref(false)
const evalError = ref('')

async function loadEval() {
  loadingEval.value = true
  evalError.value = ''
  try {
    const params = { page: evalPage.value, size: evalSize }
    if (evalFilters.batchId) params.batchId = evalFilters.batchId
    if (evalFilters.algorithm) params.algorithm = evalFilters.algorithm
    const data = await http.get('/admin/rec/eval-reports', { params })
    evalList.value = data.list || []
    evalTotal.value = data.total || 0
  } catch (e) { evalError.value = e.message || '评测报告加载失败' } finally { loadingEval.value = false }
}
function searchEval() { evalPage.value = 1; loadEval() }
function resetEval() { evalFilters.batchId = ''; evalFilters.algorithm = ''; searchEval() }

const latestBatch = computed(() => evalList.value[0] || null)
const latestBatchRows = computed(() => {
  const first = latestBatch.value
  if (!first) return []
  const rows = evalList.value.filter(r => r.batchId === first.batchId)
  const maxNdcg = Math.max(0, ...rows.map(r => Number(r.ndcgAtK) || 0))
  return ALGORITHMS.map(a => {
    const r = rows.find(x => x.algorithm === a)
    if (!r) return null
    return {
      ...r,
      color: ALGO_COLORS[a] || '#14A89E',
      width: maxNdcg > 0 ? Math.max(2, Math.round((Number(r.ndcgAtK) || 0) / maxNdcg * 100)) : 2
    }
  }).filter(Boolean)
})

const triggering = ref('')
const lastJob = ref(null)
async function triggerJob(jobType) {
  if (triggering.value) return
  triggering.value = jobType
  try {
    const res = await http.post('/admin/rec/jobs', { jobType })
    lastJob.value = res
    toast(`任务已提交：${jobType}（任务 ID ${res.jobId}），可在任务中心查看结果`, 'success', 3400)
  } catch (e) { toastError(e, '任务触发失败') } finally { triggering.value = '' }
}

onMounted(() => {
  loadDashboard()
  loadConfigs(true)
  loadEval()
})
</script>
