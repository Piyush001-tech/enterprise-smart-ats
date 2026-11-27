let applications=[],jobs=[],candidates=[];
const tbody=document.getElementById("applicationsTable"),msg=document.getElementById("applicationMessage");
async function loadApplications(){
 try{
  [applications,jobs,candidates]=await Promise.all([api("/applications"),api("/jobs"),api("/candidates")]);
  renderApplications();
 }catch(e){msg.textContent="Could not load applications: "+e.message;}
}
function renderApplications(){
 const q=document.getElementById("applicationSearch").value.toLowerCase();
 const status=document.getElementById("statusFilter").value;
 const jm=new Map(jobs.map(j=>[j.id,j.title])),cm=new Map(candidates.map(c=>[c.id,c.fullName]));
 const rows=applications.filter(a=>(status==="ALL"||a.status===status)&&
  (`${a.id} ${cm.get(a.candidateId)||""} ${jm.get(a.jobId)||""}`).toLowerCase().includes(q));
 tbody.innerHTML=rows.length?rows.map(a=>`<tr>
 <td>#${a.id}</td><td>${esc(cm.get(a.candidateId)||"Candidate #"+a.candidateId)}</td>
 <td>${esc(jm.get(a.jobId)||"Job #"+a.jobId)}</td>
 <td>${Number(a.matchScore||0).toFixed(1)}%</td><td><span class="pill">${esc(a.status||"APPLIED")}</span></td>
 <td><button class="btn small" data-status="${a.id}|SHORTLISTED">Shortlist</button>
 <button class="btn small danger" data-status="${a.id}|REJECTED">Reject</button>
 <button class="btn small secondary" data-interview="${a.id}">Interview</button></td></tr>`).join("")
 :'<tr><td colspan="6">No applications found.</td></tr>';
 tbody.querySelectorAll("[data-status]").forEach(b=>b.onclick=()=>updateStatus(b.dataset.status));
 tbody.querySelectorAll("[data-interview]").forEach(b=>b.onclick=()=>scheduleForApplication(+b.dataset.interview));
}
async function updateStatus(value){
 const [id,status]=value.split("|");
 try{await api(`/applications/${id}/status?status=${encodeURIComponent(status)}`,{method:"PUT"});msg.textContent="Application status updated.";await loadApplications();}
 catch(e){msg.textContent="Status update failed: "+e.message;}
}
async function scheduleForApplication(id){
 const date=prompt("Interview date and time (YYYY-MM-DDTHH:MM):");
 if(!date)return;
 const type=prompt("Interview type (Online, In-person, Phone, Technical, HR):","Online")||"Online";
 const interviewer=prompt("Interviewer name:","Recruiter")||"";
 const link=prompt("Meeting link or location:","")||"";
 try{
  await api("/interviews",{method:"POST",body:JSON.stringify({
   applicationId:id,interviewDate:date.length===16?date+":00":date,
   interviewType:type,interviewerName:interviewer,meetingLink:link,status:"SCHEDULED"
  })});
  await api(`/applications/${id}/status?status=INTERVIEW`,{method:"PUT"});
  msg.textContent="Interview scheduled.";await loadApplications();
 }catch(e){msg.textContent="Could not schedule interview: "+e.message;}
}
document.getElementById("applicationSearch").oninput=renderApplications;
document.getElementById("statusFilter").onchange=renderApplications;
loadApplications();
