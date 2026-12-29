<script setup>
import { ref, onMounted } from 'vue'
import { get, post } from './api'
import Login from './views/Login.vue'
import Dashboard from './views/Dashboard.vue'

const me = ref(null)
const ready = ref(false)

async function loadMe() {
  if (!localStorage.getItem('token')) { me.value = null; ready.value = true; return }
  try { me.value = await get('/auth/me') } catch (e) { me.value = null; localStorage.removeItem('token') }
  ready.value = true
}

async function onLogin(token) {
  localStorage.setItem('token', token)
  await loadMe()
}

async function logout() {
  try { await post('/auth/logout') } catch (e) { /* 忽略，本地仍清除 */ }
  localStorage.removeItem('token')
  me.value = null
}

onMounted(loadMe)
</script>

<template>
  <div v-if="ready">
    <Login v-if="!me" @login="onLogin" />
    <Dashboard v-else :me="me" @logout="logout" @refresh="loadMe" />
  </div>
  <div v-else class="loading">正在连接后端…</div>
</template>
