<template>
  <div>
    <div class="admin-page-head">
      <div>
        <h2>知识库管理</h2>
        <div class="sub">维护 AI 客服使用的 FAQ、政策与使用指南文档，支持草稿编辑、分块预览、索引发布、版本回滚与商品资料同步</div>
      </div>
      <span class="pill-soft"><Icon name="shield" :size="12" /> 仅「已发布」版本参与 AI 检索与引用</span>
    </div>

    <div class="kb-stats">
      <div class="kpi-mini"><span><Icon name="book" :size="13" />文档总数</span><b>{{ stats.total === null ? '—' : stats.total }}<small>篇（含已归档）</small></b></div>
      <div class="kpi-mini"><span><Icon name="check-circle" :size="13" />已发布文档</span><b>{{ stats.published === null ? '—' : stats.published }}<small>篇可被检索</small></b></div>
      <div class="kpi-mini"><span><Icon name="edit" :size="13" />草稿（未发布）</span><b>{{ stats.draft === null ? '—' : stats.draft }}<small>篇待发布</small></b></div>
      <div class="kpi-mini"><span><Icon name="package" :size="13" />商品资料文档</span><b>{{ stats.product === null ? '—' : stats.product }}<small>由同步任务维护</small></b></div>
    </div>

    <div class="kb-layout">
      <div>
        <div class="admin-table-card">
          <div class="admin-toolbar" style="padding:14px 16px 0;margin-bottom:6px">
            <div class="admin-toolbar__left">
              <select v-model="filters.docType" class="select select--sm" style="width:124px" aria-label="按文档类型筛选" @change="search">
                <option value="">全部类型</option>
                <option value="FAQ">常见问题</option>
                <option value="POLICY">政策规则</option>
                <option value="GUIDE">使用指南</option>
                <option value="PRODUCT">商品资料</option>
              </select>
              <select v-model="filters.sourceType" class="select select--sm" style="width:124px" aria-label="按来源筛选" @change="search">
                <option value="">全部来源</option>
                <option value="MANUAL">手工创建</option>
                <option value="PRODUCT">商品同步</option>
              </select>
              <select v-model="filters.status" class="select select--sm" style="width:112px" aria-label="按状态筛选" @change="search">
                <option value="">全部状态</option>
                <option value="DRAFT">草稿</option>
                <option value="PUBLISHED">已发布</option>
                <option value="ARCHIVED">已归档</option>
              </select>
              <input v-model.trim="filters.keyword" class="input input--sm" style="width:150px" placeholder="搜索文档标题" @keyup.enter="search" />
              <button class="btn btn-primary btn-sm" type="button" @click="search"><Icon name="search" :size="14" />查询</button>
              <button class="btn btn-ghost btn-sm" type="button" @click="resetFilters">重置</button>
            </div>
          </div>
          <div class="toolbar-row" style="padding:4px 16px 8px">
            <span class="text-xs text-muted">共 {{ total }} 篇文档 · 点击任意行查看详情与版本</span>
            <div class="flex gap-8 flex-wrap">
              <button class="btn btn-outline btn-sm" type="button" :disabled="syncing" @click="syncProducts">
                <Icon :name="syncing ? 'loader' : 'refresh'" :size="15" :cls="syncing ? 'spin' : ''" />商品资料同步
              </button>
              <button class="btn btn-primary btn-sm" type="button" @click="openCreate"><Icon name="plus" :size="15" />新建文档</button>
            </div>
          </div>
          <div v-if="error" class="alert alert--danger" style="margin:0 16px 12px"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" type="button" @click="loadDocs()">重试</button></div>
          <div class="table-scroll">
            <table class="table">
              <thead><tr><th>文档</th><th>类型</th><th class="col-num">版本</th><th>状态</th><th>操作</th></tr></thead>
              <tbody>
                <tr v-if="loading && !docs.length"><td colspan="5" class="text-center text-muted" style="padding:28px">加载中…</td></tr>
                <tr v-else-if="!docs.length"><td colspan="5"><div class="empty" style="padding:32px 16px"><div class="empty__art"><Icon name="book" :size="34" /></div><h4>没有匹配的文档</h4><p>调整筛选条件，或点击「新建文档」创建一篇 FAQ / 政策 / 指南。</p></div></td></tr>
                <template v-else>
                  <tr v-for="d in docs" :key="d.id" style="cursor:pointer" :style="d.id === selectedId ? { background: 'var(--brand-25)' } : {}" @click="selectDoc(d.id)">
                    <td>
                      <div class="kb-doc-title">
                        <span class="kb-doc-ic" :class="docIconClass(d)"><Icon :name="docIcon(d)" :size="16" /></span>
                        <div style="min-width:0">
                          <div class="kb-doc-name">{{ d.title }}</div>
                          <div class="kb-doc-sub"><span class="mono">#{{ d.id }}</span><span>·</span><span>{{ sourceLabel(d.sourceType) }}</span><span>·</span><span>{{ fmtDate(d.updatedAt, false) }}</span></div>
                        </div>
                      </div>
                    </td>
                    <td><span class="tag">{{ docTypeLabel(d.docType) }}</span></td>
                    <td class="col-num">
                      <span v-if="d.activeVersionNo">v{{ d.activeVersionNo }}</span><span v-else class="text-muted">—</span>
                      <div v-if="d.draftVersionId" class="text-xs" style="color:var(--yellow-700)">有草稿</div>
                    </td>
                    <td>
                      <span class="badge badge--sm" :class="docStatusBadge(d.status)"><span class="dot"></span>{{ docStatusLabel(d.status) }}</span>
                      <div v-if="d.buildingVersionId" style="margin-top:4px"><span class="badge badge--sky badge--sm"><Icon name="loader" :size="11" cls="spin" /> 构建中</span></div>
                    </td>
                    <td><button class="link-btn" type="button" @click.stop="selectDoc(d.id)">查看</button></td>
                  </tr>
                </template>
              </tbody>
            </table>
          </div>
          <div class="admin-table-foot">
            <Pagination :page="page" :size="size" :total="total" @change="p => { page = p; loadDocs() }" />
            <span class="pill-soft"><Icon name="info" :size="12" /> 发布/回滚后 AI 索引会自动刷新</span>
          </div>
        </div>
      </div>

      <div>
        <div class="kb-detail">
          <template v-if="loadingDetail && !doc">
            <div class="kb-detail__body"><div class="skeleton skeleton--text" style="width:60%"></div><div class="skeleton skeleton--text"></div><div class="skeleton skeleton--text" style="width:80%"></div></div>
          </template>
          <template v-else-if="!doc">
            <div class="empty" style="padding:54px 20px">
              <div class="empty__art"><Icon name="book" :size="38" /></div>
              <h4>{{ detailError || '请选择左侧文档' }}</h4>
              <p v-if="detailError">文档详情加载失败，请重试。</p>
              <p v-else>点击左侧列表中的任意文档，即可在此查看正文、分块与版本记录。</p>
              <button v-if="detailError && selectedId" class="btn btn-outline btn-sm mt-8" type="button" @click="loadDetail(selectedId)">重新加载</button>
            </div>
          </template>
          <template v-else>
            <div class="kb-detail__head">
              <div class="row-between gap-8" style="align-items:flex-start">
                <h3>{{ doc.title }}</h3>
                <span class="badge badge--sm" :class="docStatusBadge(doc.status)" style="flex:none"><span class="dot"></span>{{ docStatusLabel(doc.status) }}</span>
              </div>
              <div class="kb-detail__meta">
                <span class="mono">#{{ doc.id }}</span><span>·</span><span>{{ docTypeLabel(doc.docType) }}</span><span>·</span><span>{{ sourceLabel(doc.sourceType) }}</span><span>·</span><span>更新 {{ fmtDate(doc.updatedAt) }}</span>
                <span v-if="isBuilding" class="badge badge--sky badge--sm"><Icon name="loader" :size="11" cls="spin" /> 构建中</span>
              </div>
            </div>
            <div class="kb-detail__tabs">
              <div class="tabs" style="gap:22px">
                <button class="tab" :class="{ 'is-active': activeTab === 'content' }" type="button" @click="activeTab = 'content'"><Icon name="file-text" :size="15" />正文内容</button>
                <button class="tab" :class="{ 'is-active': activeTab === 'chunks' }" type="button" @click="activeTab = 'chunks'"><Icon name="layers" :size="15" />分块预览<span class="count">{{ activeDetail?.chunks?.length || 0 }}</span></button>
                <button class="tab" :class="{ 'is-active': activeTab === 'versions' }" type="button" @click="activeTab = 'versions'"><Icon name="clock" :size="15" />版本记录<span class="count">{{ detail.versions.length }}</span></button>
              </div>
            </div>
            <div class="kb-detail__body">
              <template v-if="activeTab === 'content'">
                <div v-if="isArchived" class="alert alert--danger mb-12" style="padding:10px 12px;font-size:12px"><Icon name="ban" :size="16" /><div>该文档已归档，不再参与 AI 检索；历史版本与分块保留供审计。</div></div>
                <div v-if="isProductDoc && !isArchived" class="alert alert--info mb-12" style="padding:10px 12px;font-size:12px"><Icon name="package" :size="16" /><div>商品资料文档由同步任务按商品静态字段（名称、品牌、分类、标签、属性、描述）自动生成，不包含价格、库存等动态字段，也不支持手工编辑或发布。</div></div>
                <div v-if="isBuilding" class="alert alert--info mb-12" style="padding:10px 12px;font-size:12px"><Icon name="loader" :size="16" cls="spin" /><div>新版本正在构建索引（分块与向量化），旧生效版本仍继续对外提供检索；完成后本页会自动刷新。</div></div>
                <div v-if="detail.draft && detail.activeVersion && !isArchived" class="alert alert--warn mb-12" style="padding:10px 12px;font-size:12px"><Icon name="alert-triangle" :size="16" /><div>存在待发布草稿 <b>v{{ detail.draft.versionNo }}</b>：AI 客服仍检索当前生效版本 <b>v{{ detail.activeVersion.versionNo }}</b>，草稿需发布并完成索引后才生效。</div></div>
                <div v-else-if="detail.draft && !detail.activeVersion && !isArchived" class="alert alert--warn mb-12" style="padding:10px 12px;font-size:12px"><Icon name="alert-triangle" :size="16" /><div><b>草稿状态：</b>尚未发布，AI 客服不会检索该文档。点击下方「发布」后将自动分块、写入向量索引并生效。</div></div>
                <div class="kb-meta-grid">
                  <div class="kb-meta-item">文档类型<b>{{ docTypeLabel(doc.docType) }}</b></div>
                  <div class="kb-meta-item">当前生效版本<b>{{ detail.activeVersion ? 'v' + detail.activeVersion.versionNo + ' · ' + (detail.activeVersion.chunkCount || 0) + ' 块' : '未发布' }}</b></div>
                  <div class="kb-meta-item">草稿版本<b>{{ detail.draft ? 'v' + detail.draft.versionNo + '（待发布）' : '无' }}</b></div>
                  <div class="kb-meta-item">嵌入模型<b>{{ detail.activeVersion?.embeddingModel || '—' }}</b></div>
                </div>
                <template v-if="detail.draft">
                  <div class="text-xs fw-600 mb-8" style="color:var(--yellow-700)">草稿正文（v{{ detail.draft.versionNo }}，更新于 {{ fmtDate(detail.draft.updatedAt) }}）</div>
                  <div class="kb-doc-content">{{ detail.draft.content }}</div>
                </template>
                <template v-else-if="activeDetail">
                  <div class="text-xs fw-600 mb-8" style="color:var(--ink-500)">生效正文（v{{ activeDetail.versionNo }}）</div>
                  <div class="kb-doc-content">{{ activeDetail.content }}</div>
                </template>
                <div v-else class="note">暂无正文内容</div>
              </template>

              <template v-else-if="activeTab === 'chunks'">
                <template v-if="activeDetail && activeDetail.chunks && activeDetail.chunks.length">
                  <div class="kb-diff-note"><Icon name="check-circle" :size="14" />生效版本 v{{ activeDetail.versionNo }} 共 {{ activeDetail.chunks.length }} 个分块，用于向量检索与引用定位；分块仅展示内容摘要，不含向量数据</div>
                  <div v-for="c in activeDetail.chunks" :key="c.chunkIndex" class="kb-chunk">
                    <div class="kb-chunk__head"><span>分块 #{{ c.chunkIndex + 1 }}</span><span>{{ c.charCount }} 字 · {{ c.embeddingDim || '—' }} 维向量</span></div>
                    <div class="kb-chunk__text">{{ c.content }}</div>
                  </div>
                </template>
                <div v-else-if="isBuilding" class="empty" style="padding:34px 12px"><div class="empty__art"><Icon name="loader" :size="30" cls="spin" /></div><h4>正在构建索引</h4><p>系统正在对最新版本分块并生成向量，完成后即可在此预览。</p></div>
                <div v-else class="empty" style="padding:34px 12px">
                  <div class="empty__art"><Icon name="layers" :size="30" /></div>
                  <h4>尚未生成分块</h4>
                  <p>{{ detail.activeVersion ? '当前生效版本暂无分块数据。' : '该文档还没有可检索的分块，发布并完成索引后会自动生成。' }}</p>
                  <button v-if="publishableVersion" class="btn btn-primary btn-sm mt-8" type="button" @click="openPublish"><Icon name="upload" :size="15" />发布 v{{ publishableVersion.versionNo }} 并索引</button>
                </div>
              </template>

              <template v-else>
                <div v-if="!detail.versions.length" class="note">暂无版本记录</div>
                <div v-for="v in detail.versions" :key="v.id" class="kb-version-row">
                  <span class="kb-version-row__v">v{{ v.versionNo }}</span>
                  <div class="kb-version-row__body">
                    <div class="row gap-8 wrap items-center">
                      <span class="badge badge--sm" :class="versionBadge(v.status)"><span class="dot"></span>{{ versionLabel(v.status) }}</span>
                      <span class="text-xs text-muted">{{ v.chunkCount || 0 }} 块 · {{ v.createdBy ? '管理员 #' + v.createdBy : '系统' }}</span>
                    </div>
                    <div class="kb-version-row__meta">创建 {{ fmtDate(v.createdAt) }}<template v-if="v.activatedAt"> · 生效 {{ fmtDate(v.activatedAt) }}</template><template v-if="v.embeddingModel"> · {{ v.embeddingModel }}</template></div>
                    <div v-if="v.errorMessage" class="kb-version-row__err"><Icon name="alert-circle" :size="12" /> {{ v.errorMessage }}</div>
                  </div>
                  <div class="flex gap-8 items-center" style="flex:none">
                    <button class="link-btn" type="button" @click="openVersion(v.id)">查看</button>
                    <button v-if="publishableVersion && publishableVersion.id === v.id" class="btn btn-primary btn-sm" type="button" @click="openPublish"><Icon name="upload" :size="14" />发布</button>
                    <button v-else-if="v.status === 'SUPERSEDED' && !isArchived" class="btn btn-outline btn-sm" type="button" :disabled="isBuilding" @click="rollbackTarget = v"><Icon name="rotate-ccw" :size="14" />回滚</button>
                  </div>
                </div>
                <div class="note mt-12">仅「草稿」或「构建失败」的最新版本可发布；回滚只切换版本指向，不重新调用嵌入接口，目标版本须有有效分块且嵌入模型与当前配置一致。</div>
              </template>
            </div>
            <div v-if="!isArchived" class="kb-detail__foot">
              <button v-if="!isProductDoc" class="btn btn-outline btn-sm" type="button" :disabled="loadingDetail" @click="openEdit">
                <Icon name="edit" :size="15" />{{ detail.draft ? '编辑草稿' : '新建草稿' }}
              </button>
              <button v-if="publishableVersion" class="btn btn-primary btn-sm" type="button" @click="openPublish">
                <Icon name="upload" :size="15" />发布 v{{ publishableVersion.versionNo }}
              </button>
              <span v-else-if="isBuilding" class="badge badge--sky"><Icon name="loader" :size="12" cls="spin" /> 索引构建中，完成后可再次操作</span>
              <button v-if="isProductDoc" class="btn btn-outline btn-sm" type="button" :disabled="syncing" @click="syncProducts">
                <Icon :name="syncing ? 'loader' : 'refresh'" :size="15" :cls="syncing ? 'spin' : ''" />触发商品资料同步
              </button>
              <button v-if="!isProductDoc" class="btn btn-danger-soft btn-sm" style="margin-left:auto" type="button" :disabled="isBuilding" @click="deleteOpen = true">
                <Icon name="trash" :size="15" />归档
              </button>
            </div>
          </template>
        </div>
      </div>
    </div>

    <Modal :open="editModal.open" :title="editModal.mode === 'create' ? '新建知识文档' : '编辑文档草稿'" :sub="editModal.mode === 'create' ? '保存后生成 v1 草稿，发布前不会被 AI 客服检索' : '保存后会更新当前草稿；若没有草稿则创建新草稿版本，不影响当前生效版本'" size="lg" @close="closeEdit">
      <div v-if="editModal.error" class="alert alert--danger mb-12"><Icon name="alert-circle" :size="17" /><div class="flex-1">{{ editModal.error }}</div></div>
      <div class="field mb-12">
        <label class="label">文档标题 <span class="req">*</span></label>
        <input v-model="editModal.title" class="input" maxlength="150" placeholder="例如：会员等级与权益说明" />
      </div>
      <div v-if="editModal.mode === 'create'" class="field mb-12">
        <label class="label">文档类型 <span class="req">*</span></label>
        <select v-model="editModal.docType" class="select" style="max-width:240px">
          <option value="FAQ">常见问题（FAQ）</option>
          <option value="POLICY">政策规则（POLICY）</option>
          <option value="GUIDE">使用指南（GUIDE）</option>
        </select>
      </div>
      <div class="field">
        <label class="label">文档正文 <span class="req">*</span><span class="text-xs text-muted" style="margin-left:auto">{{ editModal.content.length }} / 50000 字</span></label>
        <textarea v-model="editModal.content" class="textarea" style="min-height:230px" maxlength="50000" placeholder="输入文档正文内容，支持多段落文本；发布后系统会自动分块并写入向量索引"></textarea>
      </div>
      <div class="alert alert--info mt-12" style="padding:10px 12px;font-size:12px"><Icon name="info" :size="16" /><div>保存为草稿不会影响当前生效版本；请在右侧详情点击「发布」后，AI 客服才会检索新内容。发布需要服务端配置 AI 密钥。</div></div>
      <template #foot>
        <button class="btn btn-ghost" type="button" @click="closeEdit">取消</button>
        <button class="btn btn-primary" type="button" :disabled="editModal.saving" @click="saveEdit">
          <Icon :name="editModal.saving ? 'loader' : 'check'" :size="16" :cls="editModal.saving ? 'spin' : ''" />保存为草稿
        </button>
      </template>
    </Modal>

    <Modal :open="publishOpen" title="发布知识库版本" :sub="doc ? doc.title : ''" @close="publishOpen = false">
      <template v-if="publishableVersion">
        <div class="mb-12">
          <span class="badge badge--yellow badge--sm"><span class="dot"></span>{{ versionLabel(publishableVersion.status) }} v{{ publishableVersion.versionNo }}</span>
          <span class="text-sm" style="margin-left:8px">发布后将进入「构建中」，系统调用嵌入模型完成分块向量化，成功后才切换为生效版本。</span>
        </div>
        <div class="alert alert--brand mb-12" style="padding:10px 12px;font-size:12.5px">
          <Icon name="info" :size="17" />
          <div>发布依赖服务端配置 <code>SILICONFLOW_API_KEY</code>（嵌入模型）。未配置时接口会直接返回 <b>AI_NOT_CONFIGURED</b>，版本状态保持不变；构建失败时旧生效版本继续生效，失败原因可在版本记录与任务中心查看。</div>
        </div>
        <div class="hint">当前生效版本：{{ detail?.activeVersion ? 'v' + detail.activeVersion.versionNo : '无（首次发布）' }}；发布后 AI 回答中的引用会展示新版本内容。</div>
      </template>
      <template #foot>
        <button class="btn btn-ghost" type="button" @click="publishOpen = false">取消</button>
        <button class="btn btn-primary" type="button" :disabled="publishing" @click="confirmPublish">
          <Icon :name="publishing ? 'loader' : 'upload'" :size="16" :cls="publishing ? 'spin' : ''" />确认发布
        </button>
      </template>
    </Modal>

    <Modal :open="!!rollbackTarget" title="回滚知识库版本" :sub="doc ? doc.title : ''" @close="rollbackTarget = null">
      <p class="text-sm" style="line-height:1.8">将把文档的生效版本切换为历史版本 <b>v{{ rollbackTarget?.versionNo }}</b>（{{ rollbackTarget?.chunkCount || 0 }} 个分块）。回滚不会重新调用嵌入接口，仅在同一事务中切换版本状态并刷新向量索引。目标版本必须为历史生效版本且嵌入模型与当前配置一致，否则会被拒绝。</p>
      <template #foot>
        <button class="btn btn-ghost" type="button" @click="rollbackTarget = null">取消</button>
        <button class="btn btn-primary" type="button" :disabled="rollingBack" @click="confirmRollback"><Icon v-if="rollingBack" name="loader" :size="16" cls="spin" />确认回滚</button>
      </template>
    </Modal>

    <Modal :open="deleteOpen" title="归档知识文档" :sub="doc ? doc.title : ''" @close="deleteOpen = false">
      <p class="text-sm" style="line-height:1.8">归档后该文档不再被 AI 客服检索，标题会从文档列表以「已归档」状态展示；历史版本与分块保留供审计排查，不可再编辑或发布，也不可恢复。确认归档吗？</p>
      <template #foot>
        <button class="btn btn-ghost" type="button" @click="deleteOpen = false">取消</button>
        <button class="btn btn-danger" type="button" :disabled="deleting" @click="confirmDelete"><Icon v-if="deleting" name="loader" :size="16" cls="spin" />确认归档</button>
      </template>
    </Modal>

    <Modal :open="versionModalOpen" :title="versionModal ? '版本详情 · v' + versionModal.versionNo : '版本详情'" size="lg" @close="versionModalOpen = false">
      <div v-if="versionModalLoading" class="text-sm text-muted" style="padding:20px 0">正在加载版本详情…</div>
      <div v-else-if="versionModalError" class="alert alert--danger"><Icon name="alert-triangle" :size="17" /><div class="flex-1">{{ versionModalError }}</div></div>
      <template v-else-if="versionModal">
        <div class="kb-meta-grid">
          <div class="kb-meta-item">版本状态<b>{{ versionLabel(versionModal.status) }} · v{{ versionModal.versionNo }}</b></div>
          <div class="kb-meta-item">分块数量<b>{{ versionModal.chunkCount || 0 }} 块</b></div>
          <div class="kb-meta-item">嵌入模型<b>{{ versionModal.embeddingModel || '—' }}</b></div>
          <div class="kb-meta-item">内容哈希<b style="font-size:11px">{{ versionModal.contentHash || '—' }}</b></div>
          <div class="kb-meta-item">创建时间<b>{{ fmtDate(versionModal.createdAt) }}</b></div>
          <div class="kb-meta-item">生效时间<b>{{ versionModal.activatedAt ? fmtDate(versionModal.activatedAt) : '未生效' }}</b></div>
        </div>
        <div v-if="versionModal.errorMessage" class="alert alert--danger mb-12" style="padding:10px 12px;font-size:12px"><Icon name="alert-circle" :size="16" /><div>{{ versionModal.errorMessage }}</div></div>
        <div class="field mb-12">
          <label class="label">版本正文（{{ (versionModal.content || '').length }} 字）</label>
          <div class="kb-doc-content" style="max-height:220px;overflow:auto;border:1px solid var(--line-soft);border-radius:12px;padding:12px;background:var(--surface-soft)">{{ versionModal.content || '（无正文）' }}</div>
        </div>
        <div class="field">
          <label class="label">分块列表（{{ (versionModal.chunks || []).length }} 个）</label>
          <div v-if="versionModal.chunks && versionModal.chunks.length" style="max-height:240px;overflow:auto">
            <div v-for="c in versionModal.chunks" :key="c.chunkIndex" class="kb-chunk">
              <div class="kb-chunk__head"><span>分块 #{{ c.chunkIndex + 1 }}</span><span>{{ c.charCount }} 字 · {{ c.embeddingDim || '—' }} 维</span></div>
              <div class="kb-chunk__text">{{ c.content }}</div>
            </div>
          </div>
          <div v-else class="note">该版本暂无分块（草稿需发布构建后才有分块；失败版本不会保留分块）。</div>
        </div>
      </template>
      <template #foot>
        <button class="btn btn-outline" type="button" @click="versionModalOpen = false">关闭</button>
      </template>
    </Modal>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { fmtDate } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const DOC_TYPE_LABELS = { FAQ: '常见问题', POLICY: '政策规则', GUIDE: '使用指南', PRODUCT: '商品资料' }
const docTypeLabel = t => DOC_TYPE_LABELS[t] || t || '—'
const sourceLabel = s => ({ MANUAL: '手工创建', PRODUCT: '商品同步' }[s] || s || '—')
const docIcon = d => ({ PRODUCT: 'package', POLICY: 'shield', GUIDE: 'book' }[d.docType] || 'file-text')
const docIconClass = d => ({ PRODUCT: 'kb-doc-ic--sky', POLICY: 'kb-doc-ic--yellow', GUIDE: 'kb-doc-ic--green' }[d.docType] || 'kb-doc-ic--brand')
const docStatusLabel = s => ({ DRAFT: '草稿', PUBLISHED: '已发布', ARCHIVED: '已归档' }[s] || s || '—')
const docStatusBadge = s => ({ DRAFT: 'badge--yellow', PUBLISHED: 'badge--green', ARCHIVED: 'badge--gray' }[s] || 'badge--gray')
const versionLabel = s => ({ DRAFT: '草稿', BUILDING: '构建中', ACTIVE: '生效中', SUPERSEDED: '历史版本', FAILED: '构建失败' }[s] || s || '—')
const versionBadge = s => ({ DRAFT: 'badge--yellow', BUILDING: 'badge--sky', ACTIVE: 'badge--green', SUPERSEDED: 'badge--gray', FAILED: 'badge--rose' }[s] || 'badge--gray')

const filters = reactive({ docType: '', sourceType: '', status: '', keyword: '' })
const docs = ref([])
const total = ref(0)
const page = ref(1)
const size = 6
const loading = ref(false)
const error = ref('')
const stats = reactive({ total: null, published: null, draft: null, product: null })

const selectedId = ref(null)
const detail = ref(null)
const activeDetail = ref(null)
const activeTab = ref('content')
const loadingDetail = ref(false)
const detailError = ref('')

const doc = computed(() => detail.value?.document || null)
const isProductDoc = computed(() => doc.value?.sourceType === 'PRODUCT')
const isArchived = computed(() => !!doc.value?.deletedAt)
const isBuilding = computed(() => (detail.value?.versions || []).some(v => v.status === 'BUILDING'))
const publishableVersion = computed(() => {
  if (!detail.value || isBuilding.value || isProductDoc.value || isArchived.value) return null
  return (detail.value.versions || []).find(v => v.status === 'DRAFT' || v.status === 'FAILED') || null
})

async function loadStats() {
  try {
    const [all, pub, draft, prod] = await Promise.all([
      http.get('/admin/kb/documents', { params: { page: 1, size: 1 } }),
      http.get('/admin/kb/documents', { params: { status: 'PUBLISHED', page: 1, size: 1 } }),
      http.get('/admin/kb/documents', { params: { status: 'DRAFT', page: 1, size: 1 } }),
      http.get('/admin/kb/documents', { params: { sourceType: 'PRODUCT', page: 1, size: 1 } })
    ])
    stats.total = all.total || 0
    stats.published = pub.total || 0
    stats.draft = draft.total || 0
    stats.product = prod.total || 0
  } catch (e) { /* 统计不影响主列表 */ }
}

function listParams() {
  const params = { page: page.value, size }
  if (filters.docType) params.docType = filters.docType
  if (filters.sourceType) params.sourceType = filters.sourceType
  if (filters.status) params.status = filters.status
  if (filters.keyword) params.keyword = filters.keyword
  return params
}

async function fetchDocs() {
  const data = await http.get('/admin/kb/documents', { params: listParams() })
  docs.value = data.list || []
  total.value = data.total || 0
}

async function loadDocs() {
  loading.value = true
  error.value = ''
  try {
    await fetchDocs()
    if (selectedId.value && docs.value.some(d => d.id === selectedId.value)) return
    if (docs.value.length) {
      await selectDoc(docs.value[0].id, true)
    } else {
      selectedId.value = null
      detail.value = null
      activeDetail.value = null
    }
  } catch (e) { error.value = e.message || '知识文档加载失败' } finally { loading.value = false }
}

async function refreshListQuietly() {
  try { await fetchDocs() } catch (e) { /* 静默刷新失败忽略 */ }
}

async function loadDetail(id, quiet = false) {
  if (!quiet) loadingDetail.value = true
  detailError.value = ''
  try {
    const d = await http.get(`/admin/kb/documents/${id}`)
    if (selectedId.value !== id) return
    let ad = null
    if (d.activeVersion?.id) {
      try {
        const vd = await http.get(`/admin/kb/versions/${d.activeVersion.id}`)
        if (selectedId.value !== id) return
        ad = vd
      } catch (e) { ad = null }
    }
    detail.value = d
    activeDetail.value = ad
  } catch (e) {
    if (!quiet) { detailError.value = e.message || '文档详情加载失败'; detail.value = null; activeDetail.value = null }
  } finally { if (!quiet) loadingDetail.value = false }
}

async function selectDoc(id, force = false) {
  if (!force && selectedId.value === id && detail.value && detail.value.document.id === id) return
  selectedId.value = id
  activeTab.value = 'content'
  detail.value = null
  activeDetail.value = null
  await loadDetail(id)
}

function search() { page.value = 1; loadDocs() }
function resetFilters() {
  Object.assign(filters, { docType: '', sourceType: '', status: '', keyword: '' })
  page.value = 1
  loadDocs()
}

// ---------- 新建 / 编辑草稿 ----------
const editModal = reactive({ open: false, mode: 'create', docId: null, title: '', docType: 'FAQ', content: '', saving: false, error: '' })

function openCreate() {
  Object.assign(editModal, { open: true, mode: 'create', docId: null, title: '', docType: 'FAQ', content: '', saving: false, error: '' })
}
function openEdit() {
  if (!doc.value || isProductDoc.value) return
  const content = detail.value.draft ? detail.value.draft.content : (activeDetail.value?.content || '')
  Object.assign(editModal, { open: true, mode: 'edit', docId: doc.value.id, title: doc.value.title, docType: doc.value.docType, content, saving: false, error: '' })
}
function closeEdit() {
  if (editModal.saving) return
  editModal.open = false
}
async function saveEdit() {
  const title = (editModal.title || '').trim()
  const content = editModal.content || ''
  if (title.length < 1 || title.length > 150) { editModal.error = '文档标题长度需为 1-150 字'; return }
  if (!content.trim()) { editModal.error = '文档正文不能为空'; return }
  if (content.length > 50000) { editModal.error = '文档正文长度不能超过 50000 字'; return }
  editModal.error = ''
  editModal.saving = true
  try {
    if (editModal.mode === 'create') {
      const res = await http.post('/admin/kb/documents', { title, docType: editModal.docType, content })
      editModal.open = false
      toast(`文档已创建为草稿（v${res.versionNo}），发布后才会被 AI 客服检索`, 'success', 3200)
      Object.assign(filters, { docType: '', sourceType: '', status: '', keyword: '' })
      page.value = 1
      selectedId.value = null
      detail.value = null
      activeDetail.value = null
      await Promise.all([loadDocs(), loadStats()])
      if (docs.value.some(d => d.id === res.documentId)) await selectDoc(res.documentId, true)
    } else {
      const id = editModal.docId
      const res = await http.put(`/admin/kb/documents/${id}`, { title, content })
      editModal.open = false
      toast(`草稿已保存为 v${res.versionNo}，当前生效版本暂未变化；点击「发布」后才会生效`, 'success', 3400)
      selectedId.value = id
      await Promise.all([loadDetail(id, true), refreshListQuietly(), loadStats()])
    }
  } catch (e) {
    editModal.error = e.message || '保存失败'
    toastError(e, '保存失败')
  } finally { editModal.saving = false }
}

// ---------- 发布 ----------
const publishOpen = ref(false)
const publishing = ref(false)
function openPublish() {
  if (!publishableVersion.value) return
  publishOpen.value = true
}
async function confirmPublish() {
  const v = publishableVersion.value
  if (!v) { publishOpen.value = false; return }
  publishing.value = true
  try {
    const res = await http.post(`/admin/kb/versions/${v.id}/publish`)
    publishOpen.value = false
    toast(`已提交索引构建任务（任务 ID ${res.jobId}），构建完成后 v${v.versionNo} 生效；可在任务中心查看结果`, 'success', 4000)
    if (selectedId.value) await loadDetail(selectedId.value, true)
    await Promise.all([refreshListQuietly(), loadStats()])
    startPolling(1)
  } catch (e) {
    publishOpen.value = false
    toastError(e, '发布失败')
    if (selectedId.value) await loadDetail(selectedId.value, true)
    await Promise.all([refreshListQuietly(), loadStats()])
  } finally { publishing.value = false }
}

// ---------- 回滚 ----------
const rollbackTarget = ref(null)
const rollingBack = ref(false)
async function confirmRollback() {
  const target = rollbackTarget.value
  const id = doc.value?.id
  if (!target || !id) return
  rollingBack.value = true
  try {
    const res = await http.post(`/admin/kb/documents/${id}/rollback`, { versionId: target.id })
    rollbackTarget.value = null
    toast(`已回滚至 v${res.activeVersionNo}，向量索引已刷新`, 'success', 3200)
    await Promise.all([loadDetail(id, true), refreshListQuietly(), loadStats()])
  } catch (e) { rollbackTarget.value = null; toastError(e, '回滚失败') } finally { rollingBack.value = false }
}

// ---------- 归档 ----------
const deleteOpen = ref(false)
const deleting = ref(false)
async function confirmDelete() {
  const id = doc.value?.id
  if (!id) return
  deleting.value = true
  try {
    await http.delete(`/admin/kb/documents/${id}`)
    deleteOpen.value = false
    toast('文档已归档，不再参与 AI 检索', 'success')
    selectedId.value = null
    detail.value = null
    activeDetail.value = null
    await Promise.all([loadDocs(), loadStats()])
  } catch (e) { deleteOpen.value = false; toastError(e, '归档失败') } finally { deleting.value = false }
}

// ---------- 商品资料同步 ----------
const syncing = ref(false)
async function syncProducts() {
  if (syncing.value) return
  syncing.value = true
  try {
    const res = await http.post('/admin/kb/product-sync')
    toast(`商品资料同步任务已提交（任务 ID ${res.jobId}）；若未配置 AI 密钥任务会以 AI_NOT_CONFIGURED 失败，可在任务中心查看`, 'success', 4200)
    startPolling(4)
  } catch (e) { toastError(e, '商品资料同步触发失败') } finally { syncing.value = false }
}

// ---------- 版本详情 ----------
const versionModalOpen = ref(false)
const versionModal = ref(null)
const versionModalLoading = ref(false)
const versionModalError = ref('')
async function openVersion(versionId) {
  versionModalOpen.value = true
  versionModal.value = null
  versionModalError.value = ''
  versionModalLoading.value = true
  try {
    versionModal.value = await http.get(`/admin/kb/versions/${versionId}`)
  } catch (e) { versionModalError.value = e.message || '版本详情加载失败' } finally { versionModalLoading.value = false }
}

// ---------- 构建/同步轮询 ----------
let pollTimer = null
function stopPolling() {
  if (pollTimer) { clearInterval(pollTimer); pollTimer = null }
}
function startPolling(minTicks = 0) {
  stopPolling()
  let ticks = 0
  pollTimer = setInterval(async () => {
    ticks++
    if (ticks > 40) { stopPolling(); return }
    if (selectedId.value) await loadDetail(selectedId.value, true)
    await refreshListQuietly()
    loadStats()
    if (!isBuilding.value && ticks >= minTicks) stopPolling()
  }, 3000)
}

onMounted(async () => {
  loadStats()
  await loadDocs()
  if (isBuilding.value) startPolling(1)
})
onBeforeUnmount(stopPolling)
</script>
