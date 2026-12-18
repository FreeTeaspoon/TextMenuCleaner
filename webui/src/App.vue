<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import {
  MiuixButton,
  MiuixCard,
  MiuixIconButton,
  MiuixScrollArea,
  MiuixSmallTitle,
  MiuixSnackbarHost,
  MiuixSwitchPreference,
  MiuixTopAppBar,
  showSnackbar,
} from "miuix-vue";
import { Refresh } from "miuix-vue/icons";
import { exec } from "kernelsu";
import "miuix-vue/style.css";
import "./theme.css";

const MOD = "/data/adb/modules/text_menu_cleaner_global";
const ACTIONS = [
  { key: "search", title: "Hide Search", summary: "Remove Xiaomi Search from the shared toolbar" },
  { key: "translate", title: "Hide Translate", summary: "Remove Xiaomi Translate; Google Translate stays" },
  { key: "ask", title: "Hide Ask Hyper Xiaoai", summary: "Remove Ask from the shared toolbar" },
  { key: "ai_rewrite", title: "Hide AI rewrite", summary: "Remove the AI rewrite pen" },
  { key: "phrases", title: "Hide Frequent phrases", summary: "Remove saved Frequent phrases" },
];

// Google Material Design Icons rounded paths (Apache-2.0) matching CC Declutter ModuleStatusCard.
const STATUS_ICONS = {
  success:
    "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm3.88-11.71L10 14.17l-1.88-1.88c-.39-.39-1.02-.39-1.41 0-.39.39-.39 1.02 0 1.41l2.59 2.59c.39.39 1.02.39 1.41 0L17.3 9.7c.39-.39.39-1.02 0-1.41-.39-.39-1.03-.39-1.42 0z",
  off:
    "M7 12c0 .55.45 1 1 1h8c.55 0 1-.45 1-1s-.45-1-1-1H8c-.55 0-1 .45-1 1zm5-10C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8z",
  attention:
    "M12 7c.55 0 1 .45 1 1v4c0 .55-.45 1-1 1s-1-.45-1-1V8c0-.55.45-1 1-1zm-.01-5C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm1-3h-2v-2h2v2z",
  restart:
    "M11,8.75v3.68c0,0.35,0.19,0.68,0.49,0.86l3.12,1.85c0.36,0.21,0.82,0.09,1.03-0.26c0.21-0.36,0.1-0.82-0.26-1.03 l-2.87-1.71v-3.4C12.5,8.34,12.16,8,11.75,8S11,8.34,11,8.75z M21,9.5V4.21c0-0.45-0.54-0.67-0.85-0.35l-1.78,1.78 c-1.81-1.81-4.39-2.85-7.21-2.6c-4.19,0.38-7.64,3.75-8.1,7.94C2.46,16.4,6.69,21,12,21c4.59,0,8.38-3.44,8.93-7.88 c0.07-0.6-0.4-1.12-1-1.12c-0.5,0-0.92,0.37-0.98,0.86c-0.43,3.49-3.44,6.19-7.05,6.14c-3.71-0.05-6.84-3.18-6.9-6.9 C4.94,8.2,8.11,5,12,5c1.93,0,3.68,0.79,4.95,2.05l-2.09,2.09C14.54,9.46,14.76,10,15.21,10h5.29C20.78,10,21,9.78,21,9.5z",
  unknown:
    "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm-1-4h2v2h-2zm1.61-9.96c-2.06-.3-3.88.97-4.43 2.79-.18.58.26 1.17.87 1.17h.2c.41 0 .74-.29.88-.67.32-.89 1.27-1.5 2.3-1.28.95.2 1.65 1.13 1.57 2.1-.1 1.34-1.62 1.63-2.45 2.88 0 .01-.01.01-.01.02-.01.02-.02.03-.03.05-.09.15-.18.32-.25.5-.01.03-.03.05-.04.08-.01.02-.01.04-.02.07-.12.34-.2.75-.2 1.25h2c0-.42.11-.77.28-1.07.02-.03.03-.06.05-.09.08-.14.18-.27.28-.39.01-.01.02-.03.03-.04.1-.12.21-.23.33-.34.96-.91 2.26-1.65 1.99-3.56-.24-1.74-1.61-3.21-3.35-3.47z",
};

const flags = reactive({
  search: true,
  translate: true,
  ask: true,
  ai_rewrite: true,
  phrases: true,
});
const loading = ref(true);
const loaded = ref(false);
const loadError = ref("");
const applying = ref(false);
const saveFailed = ref(false);
const detail = ref("");

const hiddenCount = computed(() => Object.values(flags).filter(Boolean).length);

const statusKind = computed(() => {
  if (loading.value && !loaded.value) return "checking";
  if (loadError.value && !loaded.value) return "load-error";
  if (applying.value) return "pending";
  if (saveFailed.value) return "save-failed";
  if (detail.value.startsWith("SKIPPED")) return "inactive";
  if (detail.value.startsWith("ACTIVE") && hiddenCount.value === 0) return "features-off";
  if (detail.value.startsWith("ACTIVE")) return "active";
  return "unknown";
});

const statusTitle = computed(() => {
  switch (statusKind.value) {
    case "checking":
      return "Checking status";
    case "load-error":
      return "Status unavailable";
    case "pending":
      return "Changes pending";
    case "save-failed":
      return "Changes could not be saved";
    case "inactive":
      return "Module inactive";
    case "features-off":
      return "Features off";
    case "active":
      return "Module active";
    default:
      return "Status unknown";
  }
});

const statusSummary = computed(() => {
  switch (statusKind.value) {
    case "checking":
      return "Reading module state...";
    case "load-error":
      return "Open this page from the root manager, then retry.";
    case "pending":
      return "Waiting for your settings to be applied.";
    case "save-failed":
      return "Try changing the switch again.";
    case "inactive":
      return detail.value.replace(/^SKIPPED:\s*/, "") || "Check module logs and system compatibility.";
    case "features-off":
    case "active":
      return "Your settings are applied.";
    default:
      return "Waiting for first apply.";
  }
});

const statusDetail = computed(() => {
  switch (statusKind.value) {
    case "checking":
      return "No current report";
    case "load-error":
      return loadError.value;
    case "unknown":
      return "No current report";
    default:
      return `${hiddenCount.value} of ${ACTIONS.length} actions hidden`;
  }
});

const statusTone = computed(() => {
  switch (statusKind.value) {
    case "active":
      return "success";
    case "load-error":
    case "save-failed":
    case "inactive":
      return "failure";
    case "pending":
      return "warning";
    default:
      return "neutral";
  }
});

const statusIconPath = computed(() => {
  switch (statusKind.value) {
    case "active":
      return STATUS_ICONS.success;
    case "features-off":
      return STATUS_ICONS.off;
    case "pending":
      return STATUS_ICONS.restart;
    case "load-error":
    case "save-failed":
    case "inactive":
      return STATUS_ICONS.attention;
    default:
      return STATUS_ICONS.unknown;
  }
});

function parseKv(text) {
  const out = {};
  for (const line of text.split("\n")) {
    const match = line.trim().match(/^([A-Za-z0-9_]+)=(.*)$/);
    if (match) out[match[1]] = match[2];
  }
  return out;
}

async function loadStatus() {
  const result = await exec(`sh ${MOD}/webui.sh status`);
  if (result.errno !== 0) {
    throw new Error(result.stderr || result.stdout || "status failed");
  }
  const [conf, log] = result.stdout.split("\n---\n");
  const values = parseKv(conf || "");
  for (const key of Object.keys(flags)) {
    flags[key] = values[key] === "1" || String(values[key]).toLowerCase() === "true";
  }
  detail.value = (log || "").trim();
  loaded.value = true;
  loadError.value = "";
  saveFailed.value = false;
}

async function refreshStatus(showErrorToast = false) {
  loading.value = true;
  try {
    await loadStatus();
  } catch (error) {
    const message = error?.message || "Open this page from the root manager";
    loadError.value = message;
    if (showErrorToast) {
      showSnackbar({ message });
    }
  } finally {
    loading.value = false;
  }
}

// The switch flips at once. apply.sh runs a few hundred ms later, and any
// toggles that land while it is running are folded into one more pass.
let applyTimer = null;
let running = false;
let dirty = false;

function onToggle(key, value) {
  if (!loaded.value) return;
  flags[key] = value;
  saveFailed.value = false;
  dirty = true;
  applying.value = true;
  clearTimeout(applyTimer);
  applyTimer = setTimeout(runApply, 350);
}

async function runApply() {
  if (running) return;
  running = true;
  applying.value = true;
  let last = null;
  try {
    while (dirty) {
      dirty = false;
      const args = Object.keys(flags)
        .map((item) => (flags[item] ? "1" : "0"))
        .join(" ");
      last = await exec(`sh ${MOD}/webui.sh apply ${args}`);
    }
    const line = (last?.stdout || last?.stderr || "").trim().split("\n").pop() || "";
    detail.value = line;
    if (last?.errno === 0 && line.startsWith("ACTIVE")) {
      saveFailed.value = false;
      showSnackbar({ message: "Restart apps that were already open" });
    } else {
      saveFailed.value = true;
      showSnackbar({ message: line.replace(/^SKIPPED:\s*/, "") || "Could not apply" });
      await loadStatus().catch(() => {});
    }
  } catch (error) {
    saveFailed.value = true;
    showSnackbar({ message: error?.message || "Could not apply" });
    await loadStatus().catch(() => {});
  } finally {
    running = false;
    applying.value = dirty;
    if (dirty) runApply();
  }
}

onMounted(() => {
  refreshStatus(false);
});
</script>

<template>
  <div class="app">
    <MiuixScrollArea class="app__body">
      <MiuixTopAppBar large title="Text Menu Cleaner" class="app__top-app-bar">
        <template #actions>
          <MiuixIconButton
            aria-label="Refresh status"
            :disabled="loading"
            @click="refreshStatus(true)"
          >
            <Refresh :size="24" />
          </MiuixIconButton>
        </template>
      </MiuixTopAppBar>

      <div class="app__content">
        <MiuixCard
          press-feedback="tilt"
          class="status-card"
          :class="`status-card--${statusTone}`"
        >
          <div class="status-card__inner">
            <svg
              class="status-card__icon"
              viewBox="0 0 24 24"
              aria-hidden="true"
            >
              <path :d="statusIconPath" fill="currentColor" />
            </svg>
            <div class="status-card__body">
              <div class="status-card__title">{{ statusTitle }}</div>
              <div class="status-card__summary">{{ statusSummary }}</div>
              <div class="status-card__detail">{{ statusDetail }}</div>
              <div v-if="statusKind === 'load-error'" class="status-card__retry">
                <MiuixButton @click="refreshStatus(true)">Retry</MiuixButton>
              </div>
            </div>
          </div>
        </MiuixCard>

        <MiuixSmallTitle text="Xiaomi actions" />
        <MiuixCard class="group">
          <MiuixSwitchPreference
            v-for="action in ACTIONS"
            :key="action.key"
            :title="action.title"
            :summary="action.summary"
            :disabled="!loaded"
            :model-value="flags[action.key]"
            @update:model-value="onToggle(action.key, $event)"
          />
        </MiuixCard>
      </div>
    </MiuixScrollArea>
    <MiuixSnackbarHost />
  </div>
</template>

<style>
.app {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: var(--m-color-surface);
  --m-snackbar-inset-bottom: var(--bottom-inset);
}

.app__body {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  --m-scroll-area-inset-top: calc(52px + var(--top-inset));
}

.app__top-app-bar {
  padding-top: var(--top-inset);
}

.app__content {
  width: 100%;
  max-width: 880px;
  margin: 0 auto;
  padding-top: 12px;
  padding-bottom: calc(24px + var(--bottom-inset));
  box-sizing: border-box;
}

.status-card {
  margin: 0 12px 6px;
}

.status-card--success {
  --m-card-color: #dffae4;
  --status-icon-tint: #36d167;
}

.status-card--failure {
  --m-card-color: #faeeee;
  --status-icon-tint: #d13636;
}

.status-card--warning {
  --m-card-color: #fff3d6;
  --status-icon-tint: #b78119;
}

.status-card--neutral {
  --m-card-color: var(--m-color-surface-container);
  --status-icon-tint: color-mix(
    in srgb,
    var(--m-color-on-surface-variant-summary) 45%,
    transparent
  );
}

.m-theme-dark .status-card--success {
  --m-card-color: #1a3825;
  --status-icon-tint: #36d167;
}

.m-theme-dark .status-card--failure {
  --m-card-color: #381a1a;
  --status-icon-tint: #d13636;
}

.m-theme-dark .status-card--warning {
  --m-card-color: #3b3019;
  --status-icon-tint: #e5ae43;
}

.status-card__inner {
  position: relative;
  overflow: hidden;
  width: 100%;
}

.status-card__icon {
  position: absolute;
  right: -50px;
  bottom: -38px;
  width: 170px;
  height: 170px;
  color: var(--status-icon-tint);
  pointer-events: none;
}

[dir="rtl"] .status-card__icon {
  right: auto;
  left: -50px;
}

.status-card__body {
  position: relative;
  z-index: 1;
  padding: 16px;
  color: var(--m-color-on-surface);
}

.status-card__title {
  font-size: 20px;
  font-weight: 600;
  line-height: 1.25;
}

.status-card__summary {
  margin-top: 2px;
  font-size: 14px;
  font-weight: 500;
  line-height: 1.35;
  opacity: 0.8;
}

.status-card__detail {
  margin-top: 36px;
  font-size: 14px;
  font-weight: 500;
  line-height: 1.35;
  opacity: 0.8;
}

.status-card__retry {
  margin-top: 12px;
}

.group {
  margin: 0 12px 6px;
}

.m-basic-component__summary {
  white-space: pre-line;
}
</style>
