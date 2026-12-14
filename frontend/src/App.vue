<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from './stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const isAuthPage = computed(() => route.meta.public === true)

async function logout() {
  await auth.logout()
  ElMessage.success('已退出登录')
  await router.replace('/login')
}
</script>

<template>
  <RouterView v-if="isAuthPage" />
  <div v-else class="app-shell">
    <aside class="app-sidebar" aria-label="主导航">
      <div class="brand">
        <span class="brand-mark">成</span>
        <span class="brand-copy">
          <strong>成长追踪</strong>
          <small>把想法变成行动</small>
        </span>
      </div>
      <nav class="app-nav">
        <RouterLink to="/" class="nav-item">
          <span class="nav-glyph">◎</span>
          <span>方向</span>
        </RouterLink>
      </nav>
      <div class="sidebar-account">
        <span class="account-name" :title="auth.user?.username">
          {{ auth.user?.username }}
        </span>
        <button class="account-logout" type="button" @click="logout">
          退出登录
        </button>
      </div>
      <button
        class="mobile-logout"
        type="button"
        aria-label="退出登录"
        @click="logout"
      >
        退出
      </button>
    </aside>
    <main class="app-main">
      <RouterView />
    </main>
  </div>
</template>

<style scoped lang="scss">
@use './styles/breakpoints' as bp;

.app-shell {
  min-height: 100vh;
}

.app-sidebar {
  position: fixed;
  z-index: 20;
  right: 0;
  bottom: 0;
  left: 0;
  height: calc(64px + env(safe-area-inset-bottom));
  padding-bottom: env(safe-area-inset-bottom);
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid rgba(31, 36, 38, 0.08);
  backdrop-filter: blur(16px);
}

.brand {
  display: none;
}

.app-nav {
  display: flex;
  justify-content: center;
}

.nav-item {
  min-width: 112px;
  min-height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border-radius: 10px;
  color: var(--muted);
  font-weight: 650;
  text-decoration: none;
  transition:
    color 160ms ease,
    background 160ms ease;
}

.nav-item.router-link-active {
  color: var(--primary);
  background: var(--primary-soft);
}

.nav-glyph {
  font-size: 20px;
  line-height: 1;
}

.sidebar-account {
  display: none;
}

.mobile-logout {
  position: absolute;
  right: 14px;
  min-width: 48px;
  min-height: 40px;
  padding: 0 10px;
  border: 0;
  border-radius: var(--radius-button);
  color: var(--muted);
  background: rgba(255, 255, 255, 0.72);
  font-weight: 650;
  cursor: pointer;
}

.mobile-logout:hover {
  background: #fff;
}

.app-main {
  width: 100%;
  min-width: 0;
  padding: 22px 16px calc(88px + env(safe-area-inset-bottom));
}

@include bp.tablet {
  .app-main {
    max-width: 720px;
    margin: 0 auto;
    padding: 32px 24px 100px;
  }
}

@include bp.desktop {
  .app-sidebar {
    top: 0;
    right: auto;
    bottom: 0;
    width: 240px;
    height: auto;
    padding: 30px 18px;
    flex-direction: column;
    align-items: stretch;
    justify-content: flex-start;
    border-top: 0;
    border-right: 1px solid rgba(31, 36, 38, 0.08);
  }

  .brand {
    display: flex;
    align-items: center;
    gap: 11px;
    padding: 0 10px 28px;
  }

  .brand-mark {
    width: 38px;
    height: 38px;
    display: grid;
    place-items: center;
    border-radius: 12px;
    color: #fff;
    background: var(--primary);
    font-weight: 800;
  }

  .brand-copy {
    display: grid;
    gap: 2px;
  }

  .brand-copy strong {
    color: var(--text);
    font-size: 15px;
  }

  .brand-copy small {
    color: var(--muted);
    font-size: 11px;
  }

  .app-nav {
    display: grid;
  }

  .nav-item {
    justify-content: flex-start;
    padding: 0 14px;
  }

  .mobile-logout {
    display: none;
  }

  .sidebar-account {
    margin-top: auto;
    padding: 14px 10px 0;
    display: grid;
    gap: 8px;
    border-top: 1px solid rgba(31, 36, 38, 0.08);
  }

  .account-name {
    overflow: hidden;
    color: var(--muted);
    font-size: 12px;
    font-weight: 650;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .account-logout {
    min-height: 36px;
    border: 0;
    border-radius: var(--radius-button);
    color: var(--text);
    background: rgba(255, 255, 255, 0.72);
    cursor: pointer;
  }

  .account-logout:hover {
    background: #fff;
  }

  .app-main {
    max-width: 1200px;
    min-height: 100vh;
    margin: 0 0 0 240px;
    padding: 40px 44px 64px;
  }

  .app-main > * {
    max-width: 960px;
  }
}
</style>
