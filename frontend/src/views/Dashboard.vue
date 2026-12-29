<script setup>
import { ref, onMounted, computed } from 'vue'
import { get, post, put, del } from '../api'

const props = defineProps({ me: Object })
const emit = defineEmits(['logout', 'refresh'])

const tab = ref('orders')
const orders = ref([]), devices = ref([]), workshops = ref([]), users = ref([]), roles = ref([]), perms = ref([]), logs = ref([])
const total = ref(0), pageNum = ref(1), pageSize = ref(5)
const keyword = ref(''), status = ref(''), scope = ref('mine')
const notice = ref(''), err = ref('')
const newTitle = ref(''), newDeviceId = ref(1), newLevel = ref('HIGH')
const transitionId = ref(''), transitionRemark = ref('')

const roleNames = computed(() => (props.me.roles || []).join(' / '))
const can = (c) => (props.me.permissions || []).includes(c)

async function run(fn) {
  err.value = ''; notice.value = ''
  try { await fn() } catch (e) { err.value = '[' + (e.code || 'ERR') + '] ' + e.message }
}

async function loadOrders() {
  await run(async () => {
    const q = new URLSearchParams({ pageNum: pageNum.value, pageSize: pageSize.value, scope: scope.value })
    if (keyword.value) q.set('keyword', keyword.value)
    if (status.value) q.set('status', status.value)
    const d = await get('/work-orders?' + q.toString())
    orders.value = d.list; total.value = d.total
    notice.value = '工单加载成功，共 ' + d.total + ' 条'
  })
}
async function loadDevices() { await run(async () => { const d = await get('/devices?pageNum=1&pageSize=50'); devices.value = d.list }) }
async function loadWorkshops() { await run(async () => { const d = await get('/workshops?pageNum=1&pageSize=50'); workshops.value = d.list }) }
async function loadUsers() { await run(async () => { const d = await get('/users?pageNum=1&pageSize=50'); users.value = d.list }) }
async function loadRoles() { await run(async () => { roles.value = await get('/roles') }) }
async function loadPerms() { await run(async () => { perms.value = await get('/permissions') }) }

async function switchTab(t) {
  tab.value = t
  if (t === 'orders') await loadOrders()
  if (t === 'devices') await loadDevices()
  if (t === 'workshops') await loadWorkshops()
  if (t === 'users') await loadUsers()
  if (t === 'roles') { await loadRoles(); await loadPerms() }
}

async function createOrder() {
  await run(async () => {
    await post('/work-orders', { title: newTitle.value, deviceId: Number(newDeviceId.value), faultLevel: newLevel.value, description: '前端演示提交' })
    newTitle.value = ''; notice.value = '报修已提交（PENDING）'; await loadOrders()
  })
}
async function doTransition(action) {
  await run(async () => {
    const body = { remark: transitionRemark.value || '前端演示' }
    if (action === 'assign') body.assigneeId = 2
    await post('/work-orders/' + transitionId.value + '/' + action, body)
    notice.value = action + ' 成功'; await loadOrders()
  })
}
async function showLogs(id) { await run(async () => { logs.value = await get('/work-orders/' + id + '/logs'); notice.value = '工单 ' + id + ' 的流转日志已加载' }) }
async function deleteOrder(id) { await run(async () => { await del('/work-orders/' + id); notice.value = '已删除'; await loadOrders() }) }
async function toggleUser(u) { await run(async () => { await put('/users/' + u.id, { enabled: u.enabled ? 0 : 1 }); await loadUsers() }) }
async function grantDemo() {
  await run(async () => {
    const r = roles.value.find(x => x.roleCode === 'OPERATOR')
    if (!r) { err.value = '需要 system:role:list 权限'; return }
    await put('/roles/' + r.id + '/permissions', { permIds: [...r.permIds, 1] })
    notice.value = '已给 OPERATOR 追加 system:user:list，权限即时生效'; await loadRoles(); emit('refresh')
  })
}
async function revokeDemo() {
  await run(async () => {
    const r = roles.value.find(x => x.roleCode === 'OPERATOR')
    await put('/roles/' + r.id + '/permissions', { permIds: r.permIds.filter(id => id !== 1) })
    notice.value = '已收回'; await loadRoles(); emit('refresh')
  })
}

onMounted(() => switchTab('orders'))
</script>

<template>
  <div class="layout">
    <header>
      <div class="logo">IIoT <span>工单管理系统</span></div>
      <div class="user">
        <span class="chip">{{ roleNames }}</span>
        <strong>{{ me.username }}</strong>
        <span class="perm-count">{{ (me.permissions || []).length }} 项权限</span>
        <button class="ghost" @click="$emit('logout')">退出登录</button>
      </div>
    </header>

    <div class="body">
      <nav>
        <button v-for="t in [
          {k:'orders',n:'维修工单'},{k:'devices',n:'设备台账'},{k:'workshops',n:'车间台账'},
          {k:'users',n:'用户管理'},{k:'roles',n:'角色与权限'},{k:'me',n:'当前权限'}]"
          :key="t.k" :class="{active: tab===t.k}" @click="switchTab(t.k)">{{ t.n }}</button>
      </nav>

      <main>
        <div v-if="notice" class="msg success">{{ notice }}</div>
        <div v-if="err" class="msg error">{{ err }}</div>

        <!-- 工单 -->
        <section v-if="tab==='orders'">
          <h2>维修工单 <small>跨角色状态流转 · 分页筛选 · 数据归属校验</small></h2>
          <div class="toolbar">
            <input v-model="keyword" placeholder="标题/工单号搜索" @keyup.enter="loadOrders" />
            <select v-model="status"><option value="">全部状态</option><option>PENDING</option><option>APPROVED</option><option>IN_PROGRESS</option><option>COMPLETED</option><option>REJECTED</option></select>
            <select v-model="scope"><option value="mine">我的工单</option><option value="all">全部工单</option></select>
            <button @click="pageNum=1;loadOrders()">查询</button>
            <span class="hint">第 {{ pageNum }} 页 / 共 {{ total }} 条</span>
            <button class="ghost" @click="pageNum=Math.max(1,pageNum-1);loadOrders()">上一页</button>
            <button class="ghost" @click="pageNum++;loadOrders()">下一页</button>
          </div>
          <table>
            <thead><tr><th>ID</th><th>工单号</th><th>标题</th><th>设备</th><th>报修人</th><th>状态</th><th>故障等级</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="o in orders" :key="o.id">
                <td>{{ o.id }}</td><td><code>{{ o.orderNo }}</code></td><td>{{ o.title }}</td>
                <td>{{ o.deviceName }}</td><td>{{ o.reporterName }}</td>
                <td><span class="tag" :class="o.status.toLowerCase()">{{ o.status }}</span></td><td>{{ o.faultLevel }}</td>
                <td><button class="link" @click="showLogs(o.id)">日志</button><button class="link danger" @click="deleteOrder(o.id)">删除</button></td>
              </tr>
              <tr v-if="!orders.length"><td colspan="8" class="empty">暂无数据（或权限不足）</td></tr>
            </tbody>
          </table>

          <div class="panels">
            <div class="panel" v-if="can('workorder:create')">
              <h3>提交报修（操作工）</h3>
              <input v-model="newTitle" placeholder="报修标题" />
              <select v-model="newDeviceId"><option v-for="d in devices" :key="d.id" :value="d.id">{{ d.deviceCode }} {{ d.name }}</option></select>
              <select v-model="newLevel"><option>LOW</option><option>MEDIUM</option><option>HIGH</option><option>CRITICAL</option></select>
              <button @click="createOrder">提交工单</button>
            </div>
            <div class="panel" v-if="can('workorder:approve')">
              <h3>状态流转（主管）</h3>
              <input v-model="transitionId" placeholder="工单 ID" />
              <input v-model="transitionRemark" placeholder="备注" />
              <div class="btn-row">
                <button @click="doTransition('approve')">审批</button>
                <button @click="doTransition('reject')">驳回</button>
                <button @click="doTransition('assign')">派单</button>
                <button @click="doTransition('complete')">完工</button>
              </div>
              <p class="hint">非法跳转由后端拒绝并返回 409</p>
            </div>
            <div class="panel">
              <h3>流转日志</h3>
              <ul class="logs"><li v-for="(l,i) in logs" :key="i">{{ l.fromStatus || '-' }} → {{ l.toStatus }} ｜ {{ l.action }} ｜ {{ l.remark }}</li></ul>
            </div>
          </div>
        </section>

        <!-- 设备 -->
        <section v-if="tab==='devices'">
          <h2>设备台账 <small>车间 1:N 设备</small></h2>
          <table><thead><tr><th>ID</th><th>编号</th><th>名称</th><th>型号</th><th>车间</th><th>状态</th></tr></thead>
            <tbody><tr v-for="d in devices" :key="d.id"><td>{{ d.id }}</td><td><code>{{ d.deviceCode }}</code></td><td>{{ d.name }}</td><td>{{ d.model }}</td><td>{{ d.workshopName }}</td><td>{{ d.status }}</td></tr></tbody></table>
        </section>

        <!-- 车间 -->
        <section v-if="tab==='workshops'">
          <h2>车间台账</h2>
          <table><thead><tr><th>ID</th><th>编号</th><th>名称</th><th>位置</th><th>设备数</th></tr></thead>
            <tbody><tr v-for="w in workshops" :key="w.id"><td>{{ w.id }}</td><td><code>{{ w.workshopCode }}</code></td><td>{{ w.name }}</td><td>{{ w.location }}</td><td>{{ w.deviceCount }}</td></tr></tbody></table>
        </section>

        <!-- 用户 -->
        <section v-if="tab==='users'">
          <h2>用户管理 <small>需要 system:user:list 权限</small></h2>
          <table><thead><tr><th>ID</th><th>用户名</th><th>姓名</th><th>邮箱</th><th>状态</th><th>角色</th><th>操作</th></tr></thead>
            <tbody><tr v-for="u in users" :key="u.id"><td>{{ u.id }}</td><td>{{ u.username }}</td><td>{{ u.realName }}</td><td>{{ u.email }}</td><td>{{ u.enabled ? '启用' : '禁用' }}</td><td>{{ (u.roles||[]).join(',') }}</td>
              <td><button class="link" @click="toggleUser(u)">启用/禁用</button></td></tr></tbody></table>
        </section>

        <!-- 角色与权限 -->
        <section v-if="tab==='roles'">
          <h2>角色与权限 <small>权限可配置、即时生效</small></h2>
          <div class="btn-row"><button @click="grantDemo">演示：给 OPERATOR 追加 user:list</button><button class="ghost" @click="revokeDemo">收回</button></div>
          <table><thead><tr><th>ID</th><th>角色编码</th><th>名称</th><th>权限数</th><th>说明</th></tr></thead>
            <tbody><tr v-for="r in roles" :key="r.id"><td>{{ r.id }}</td><td><code>{{ r.roleCode }}</code></td><td>{{ r.roleName }}</td><td>{{ (r.permIds||[]).length }}</td><td>{{ r.description }}</td></tr></tbody></table>
          <h3>权限清单（{{ perms.length }} 条，接口级）</h3>
          <div class="perm-grid"><span v-for="p in perms" :key="p.id"><code>{{ p.permCode }}</code> {{ p.permName }}</span></div>
        </section>

        <!-- 当前权限 -->
        <section v-if="tab==='me'">
          <h2>当前用户的角色与权限 <small>GET /auth/me 实时联查数据库</small></h2>
          <p>用户：<strong>{{ me.username }}</strong>（ID {{ me.userId }}）｜ 角色：<span class="chip">{{ roleNames }}</span></p>
          <div class="perm-grid"><span v-for="c in me.permissions" :key="c"><code>{{ c }}</code></span></div>
          <p class="hint">共 {{ (me.permissions||[]).length }} 项。管理员修改角色权限后刷新本页即可看到变化。</p>
        </section>
      </main>
    </div>
  </div>
</template>
