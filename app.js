import { createClient } from "https://esm.sh/@supabase/supabase-js@2.89.0";

const SUPABASE_URL = "https://sfibzrpvfbvscbghbnjv.supabase.co";
const SUPABASE_PUBLISHABLE_KEY = "sb_publishable_Bsm_P8Cs6Nt32ajDPImNZw_lFOyd2dS";
const supabase = createClient(SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY, {
  auth: { persistSession: true, autoRefreshToken: true, detectSessionInUrl: true }
});

const $ = (id) => document.getElementById(id);
let currentUser = null;
let selectedAccountId = null;

function message(id, text, type = "") {
  const el = $(id);
  el.textContent = text;
  el.className = "message " + type;
}
function setConnected(text, ok = false) {
  $("connection").textContent = text;
  $("connection").className = "status " + (ok ? "online" : "");
}
function showLogin() {
  $("loginPanel").hidden = false;
  $("dashboard").hidden = true;
  setConnected("Chưa đăng nhập");
}
function showDashboard(user) {
  currentUser = user;
  $("loginPanel").hidden = true;
  $("dashboard").hidden = false;
  setConnected("Đã kết nối", true);
}
async function refreshSession() {
  const { data, error } = await supabase.auth.getSession();
  if (error) throw error;
  const user = data.session?.user;
  if (!user) return showLogin();
  if (user.app_metadata?.role !== "admin") {
    await supabase.auth.signOut();
    showLogin();
    message("loginMessage", "Tài khoản chưa được cấp quyền Admin.", "error");
    return;
  }
  showDashboard(user);
}
$("loginForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  message("loginMessage", "Đang đăng nhập…");
  const { data, error } = await supabase.auth.signInWithPassword({
    email: $("email").value.trim(),
    password: $("password").value
  });
  if (error) return message("loginMessage", error.message, "error");
  if (data.user?.app_metadata?.role !== "admin") {
    await supabase.auth.signOut();
    return message("loginMessage", "Tài khoản này không có quyền Admin.", "error");
  }
  message("loginMessage", "");
  showDashboard(data.user);
});
$("logout").addEventListener("click", async () => {
  await supabase.auth.signOut();
  selectedAccountId = null;
  $("result").hidden = true;
  showLogin();
});
$("lookup").addEventListener("click", lookupAccount);
$("accountId").addEventListener("keydown", (event) => {
  if (event.key === "Enter") lookupAccount();
});
async function lookupAccount() {
  const id = $("accountId").value.trim();
  if (!id) return message("actionMessage", "Vui lòng nhập mã tài khoản.", "error");
  selectedAccountId = id;
  $("result").hidden = true;
  message("actionMessage", "Đang kiểm tra tài khoản…");
  const { data, error } = await supabase
    .from("contra_entitlements")
    .select("account_id,pro_forever,granted_at")
    .eq("account_id", id)
    .maybeSingle();
  if (error) return message("actionMessage", "Không thể kiểm tra: " + error.message, "error");
  $("resultId").textContent = id;
  const isPro = data?.pro_forever === true;
  $("proBadge").textContent = isPro ? "PRO vĩnh viễn" : "Chưa có PRO";
  $("proBadge").className = "badge " + (isPro ? "active" : "");
  $("proValue").textContent = isPro ? "PRO VĨNH VIỄN" : "FREE";
  $("grantedAt").textContent = data?.granted_at ? new Date(data.granted_at).toLocaleString("vi-VN") : "Chưa cấp";
  $("grant").disabled = isPro;
  $("grant").textContent = isPro ? "Đã có PRO vĩnh viễn" : "Cấp PRO vĩnh viễn";
  $("result").hidden = false;
  message("actionMessage", isPro ? "Tài khoản đã có quyền PRO vĩnh viễn." : "Đã tìm thấy mã tài khoản. Có thể cấp PRO.", "success");
}
$("grant").addEventListener("click", async () => {
  if (!currentUser || currentUser.app_metadata?.role !== "admin") {
    return message("actionMessage", "Phiên quản trị không hợp lệ. Vui lòng đăng nhập lại.", "error");
  }
  if (!selectedAccountId) return message("actionMessage", "Chưa chọn tài khoản.", "error");
  if (!window.confirm("Cấp PRO vĩnh viễn cho " + selectedAccountId + "?")) return;
  $("grant").disabled = true;
  message("actionMessage", "Đang cấp quyền PRO…");
  const { error } = await supabase.from("contra_entitlements").upsert({
    account_id: selectedAccountId,
    pro_forever: true,
    granted_by: currentUser.id
  }, { onConflict: "account_id" });
  if (error) {
    $("grant").disabled = false;
    return message("actionMessage", "Cấp quyền thất bại: " + error.message, "error");
  }
  message("actionMessage", "Đã cấp PRO vĩnh viễn thành công.", "success");
  await lookupAccount();
});
supabase.auth.onAuthStateChange((_event, session) => {
  if (!session) showLogin();
});
refreshSession().catch((error) => {
  showLogin();
  message("loginMessage", "Không thể kết nối Supabase: " + error.message, "error");
});