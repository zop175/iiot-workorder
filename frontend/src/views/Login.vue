<script setup>
import { ref } from 'vue'
import { post } from '../api'

const emit = defineEmits(['login'])
const username = ref('operator')
const password = ref('Operator@123')
const realName = ref('')
const email = ref('')
const mode = ref('login')
const error = ref('')
const success = ref('')
const busy = ref(false)

const accounts = [
  { role: '超级管理员', u: 'admin', p: 'Admin@123' },
  { role: '维修主管', u: 'manager', p: 'Manager@123' },
  { role: '车间操作工', u: 'operator', p: 'Operator@123' },
  { role: '双角色(技工)', u: 'tech01', p: 'Tech@123' }
]

async function submit() {
  error.value = ''; success.value = ''; busy.value = true
  try {
    if (mode.value === 'login') {
      const d = await post('/auth/login', { username: username.value, password: password.value })
      emit('login', d.token)
    } else {
      await post('/auth/register', {
        username: username.value, password: password.value,
        realName: realName.value || undefined, email: email.value || undefined
      })
      success.value = '注册成功，默认分配 OPERATOR 最低权限角色，请登录'
      mode.value = 'login'
    }
  } catch (e) { error.value = '[' + (e.code || 'ERR') + '] ' + e.message }
  finally { busy.value = false }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand">
        <div class="brand-mark">IIoT</div>
        <h1>工业设备运维工单管理系统</h1>
        <p>Equipment Maintenance Work Order System</p>
      </div>

      <div class="tabs">
        <button :class="{ active: mode === 'login' }" @click="mode = 'login'">登录</button>
        <button :class="{ active: mode === 'register' }" @click="mode = 'register'">注册</button>
      </div>

      <form @submit.prevent="submit">
        <label>用户名</label>
        <input v-model="username" placeholder="请输入用户名" autocomplete="username" />
        <label>密码</label>
        <input v-model="password" type="password" placeholder="≥6 位，含字母和数字" autocomplete="current-password" />
        <template v-if="mode === 'register'">
          <label>姓名（选填）</label>
          <input v-model="realName" placeholder="真实姓名" />
          <label>邮箱（选填）</label>
          <input v-model="email" placeholder="name@example.com" />
        </template>
        <div v-if="error" class="msg error">{{ error }}</div>
        <div v-if="success" class="msg success">{{ success }}</div>
        <button class="primary" type="submit" :disabled="busy">{{ busy ? '请稍候…' : (mode === 'login' ? '登 录' : '注 册') }}</button>
      </form>

      <div class="accounts">
        <div class="accounts-title">演示账号（点击填充）</div>
        <div v-for="a in accounts" :key="a.u" class="account" @click="username = a.u; password = a.p; mode = 'login'">
          <span>{{ a.role }}</span><code>{{ a.u }} / {{ a.p }}</code>
        </div>
      </div>
    </div>
    <div class="foot">Vue 3 + Spring Boot 3.2.5 + MySQL 8 ｜ 课程设计演示系统</div>
  </div>
</template>
