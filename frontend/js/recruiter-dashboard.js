const API = "http://localhost:8080/api";
if(sessionStorage.getItem("userRole")!=="RECRUITER") window.location.replace("login.html");
const name=document.getElementById("recruiterName");
if(name)name.textContent=sessionStorage.getItem("userName")||"Recruiter";
function logout(){sessionStorage.clear();window.location.href="login.html";}
function safe(v){return String(v??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));}
async function loadRecruiterDashboard(){
 const message=document.getElementById("dashboardMessage");
 try{
  const responses=await Promise.all([fetch(`${API}/jobs`),fetch(`${API}/applications`),fetch(`${API}/interviews`)]);
  if(responses.some(r=>!r.ok))throw new Error("Dashboard API request failed.");
  const [jobs,applications,interviews]=await Promise.all(responses.map(r=>r.json()));
  document.getElementById("activeJobsCount").textContent=jobs.filter(j=>j.active===true).length;
  document.getElementById("applicationsCount").textContent=applications.length;
  document.getElementById("shortlistedCount").textContent=applications.filter(a=>a.status==="SHORTLISTED").length;
  document.getElementById("interviewsCount").textContent=interviews.length;
  const jobMap=new Map(jobs.map(j=>[j.id,j.title]));
  const rows=[...applications].sort((a,b)=>new Date(b.appliedAt)-new Date(a.appliedAt)).slice(0,5);
  const body=document.getElementById("recentApplications");
  body.innerHTML=rows.length?rows.map(a=>`<tr><td>#${a.id}</td><td>${safe(jobMap.get(a.jobId)||"Unknown job")}</td><td>${Number(a.matchScore||0).toFixed(1)}%</td><td>${safe(a.status||"APPLIED")}</td></tr>`).join("")
   :'<tr><td colspan="4">No applications received yet.</td></tr>';
  if(message)message.textContent="Dashboard data loaded successfully.";
 }catch(e){console.error(e);if(message)message.textContent="Could not load dashboard data: "+e.message;}
}
loadRecruiterDashboard();
