import { createClient } from "https://esm.sh/@supabase/supabase-js@2.89.0";
const SUPABASE_URL="https://sfibzrpvfbvscbghbnjv.supabase.co";
const SUPABASE_PUBLISHABLE_KEY="sb_publishable_Bsm_P8Cs6Nt32ajDPImNZw_lFOyd2dS";
const FUNCTIONS_URL=SUPABASE_URL+"/functions/v1/contra-admin-grant-pro";
const $=id=>document.getElementById(id);
let selectedAccountId=null;
function message(id,text,type=""){const el=$(id);el.textContent=text;el.className="message "+type;}
function adminCode(){return $("adminCode").value.trim();}
async function callAdmin(action,account_id){
  if(!adminCode()){message("authMessage","Hãy nhập mã quản trị.","error");throw new Error("MISSING_ADMIN_CODE");}
  const response=await fetch(FUNCTIONS_URL,{method:"POST",headers:{"apikey":SUPABASE_PUBLISHABLE_KEY,"Content-Type":"application/json"},body:JSON.stringify({action,account_id,admin_code:adminCode()})});
  const data=await response.json().catch(()=>({error:"INVALID_RESPONSE"}));
  if(!response.ok||!data?.ok)throw new Error(data?.error==="INVALID_ADMIN_CODE"?"Mã quản trị không đúng.":(data?.detail||data?.error||"Yêu cầu thất bại."));
  message("authMessage","Mã quản trị hợp lệ.","success");
  return data.entitlement;
}
function showEntitlement(data,id){
  const forever=data?.pro_forever===true;
  const active=forever||(data?.expires_at&&new Date(data.expires_at)>new Date());
  $("resultId").textContent=id;
  $("proBadge").textContent=forever?"PRO vĩnh viễn · TTS":active?"PRO":"FREE";
  $("proBadge").className="badge "+(active?"active":"");
  $("proValue").textContent=forever?"PRO VĨNH VIỄN · TEXT TO SPEECH":active?(data.plan_code||"PRO có thời hạn"):"FREE";
  $("grantedAt").textContent=data?.granted_at?new Date(data.granted_at).toLocaleString("vi-VN"):"Chưa cấp";
  $("grant").disabled=forever;
  $("grant").textContent=forever?"Đã có PRO TTS vĩnh viễn":"Cấp PRO TTS vĩnh viễn";
  $("result").hidden=false;
}
async function lookupAccount(){
  const id=$("accountId").value.trim();
  if(!id)return message("actionMessage","Vui lòng nhập mã tài khoản.","error");
  selectedAccountId=id;$("result").hidden=true;message("actionMessage","Đang kiểm tra tài khoản…");
  try{const data=await callAdmin("lookup",id);showEntitlement(data,id);message("actionMessage",data?.pro_forever?"Tài khoản đã có PRO vĩnh viễn.":"Đã tìm thấy tài khoản. Có thể cấp PRO.","success");}
  catch(e){message("actionMessage","Không tra cứu được: "+e.message,"error");}
}
$("lookup").addEventListener("click",lookupAccount);
$("accountId").addEventListener("keydown",e=>{if(e.key==="Enter")lookupAccount();});
$("grant").addEventListener("click",async()=>{
  if(!selectedAccountId)return message("actionMessage","Hãy kiểm tra tài khoản trước.","error");
  if(!confirm("Cấp PRO vĩnh viễn chỉ cho 3 tính năng TTS cho "+selectedAccountId+"?"))return;
  $("grant").disabled=true;message("actionMessage","Đang cấp PRO…");
  try{const data=await callAdmin("grant",selectedAccountId);showEntitlement(data,selectedAccountId);message("actionMessage","Đã cấp PRO vĩnh viễn thành công.","success");}
  catch(e){$("grant").disabled=false;message("actionMessage","Cấp PRO thất bại: "+e.message,"error");}
});
$("connection").textContent="Máy chủ sẵn sàng";
$("connection").className="status online";
