import { createApp } from "vue";
import { setThemeMode } from "miuix-vue";
import { enableEdgeToEdge } from "kernelsu";
import App from "./App.vue";
import "./style.css";

try {
  enableEdgeToEdge(true);
} catch (_) {}

function syncMonetClass() {
  const root = document.documentElement;
  const styles = getComputedStyle(root);
  const hasMonet =
    styles.getPropertyValue("--primary").trim().length > 0 ||
    styles.getPropertyValue("--surface").trim().length > 0;
  root.classList.toggle("miuix-monet", hasMonet);
}

setThemeMode("system");
syncMonetClass();
window.addEventListener("load", syncMonetClass);
if (window.matchMedia) {
  window.matchMedia("(prefers-color-scheme: dark)").addEventListener("change", syncMonetClass);
}

createApp(App).mount("#app");
