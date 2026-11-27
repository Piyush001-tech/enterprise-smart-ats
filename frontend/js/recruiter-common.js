const API = "http://localhost:8080/api";
const role = sessionStorage.getItem("userRole");
if (role !== "RECRUITER") window.location.replace("login.html");
document.addEventListener("DOMContentLoaded", () => {
  const name = document.getElementById("recruiterName");
  if (name) name.textContent = sessionStorage.getItem("userName") || "Recruiter";
});
function logout(){sessionStorage.clear();window.location.href="login.html";}
function esc(value){
  return String(value ?? "").replace(/[&<>"']/g, c => ({
    "&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"
  })[c]);
}
async function api(path, options={}){
  const response = await fetch(API + path, {
    ...options,
    headers: {...(options.body ? {"Content-Type":"application/json"} : {}), ...(options.headers||{})}
  });
  if(!response.ok){
    const body = await response.text();
    throw new Error(body || `Request failed (${response.status})`);
  }
  if(response.status===204) return null;
  return response.json();
}
function dateText(value){
  return value ? new Date(value).toLocaleString() : "—";
}
