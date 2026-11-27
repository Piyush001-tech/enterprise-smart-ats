let interviews=[],applications=[];
const form=document.getElementById("interviewForm"),tbody=document.getElementById("interviewsTable"),msg=document.getElementById("interviewMessage");
async function loadInterviews(){
 try{
  [interviews,applications]=await Promise.all([api("/interviews"),api("/applications")]);
  const select=document.getElementById("applicationId"),current=select.value;
  select.innerHTML='<option value="">Select application</option>'+applications.map(a=>
   `<option value="${a.id}">Application #${a.id} · Candidate #${a.candidateId} · Job #${a.jobId}</option>`).join("");
  select.value=current;
  renderInterviews();
 }catch(e){msg.textContent="Could not load interviews: "+e.message;}
}
function renderInterviews(){
 tbody.innerHTML=interviews.length?interviews.map(i=>`<tr>
 <td>#${i.id}</td><td>#${i.applicationId}</td><td>${esc(dateText(i.interviewDate))}</td>
 <td>${esc(i.interviewType||"—")}</td><td>${esc(i.interviewerName||"—")}</td><td>${esc(i.status||"SCHEDULED")}</td>
 <td><button class="btn small secondary" data-edit="${i.id}">Edit</button>
 <button class="btn small danger" data-delete="${i.id}">Delete</button></td></tr>`).join("")
 :'<tr><td colspan="7">No interviews scheduled.</td></tr>';
 tbody.querySelectorAll("[data-edit]").forEach(b=>b.onclick=()=>editInterview(+b.dataset.edit));
 tbody.querySelectorAll("[data-delete]").forEach(b=>b.onclick=()=>deleteInterview(+b.dataset.delete));
}
function clearInterview(){
 form.reset();document.getElementById("interviewId").value="";
 document.getElementById("interviewFormTitle").textContent="Schedule Interview";
}
document.getElementById("clearInterview").onclick=clearInterview;
function editInterview(id){
 const i=interviews.find(x=>x.id===id);if(!i)return;
 document.getElementById("interviewId").value=i.id;
 document.getElementById("applicationId").value=i.applicationId;
 document.getElementById("interviewDate").value=i.interviewDate?i.interviewDate.slice(0,16):"";
 document.getElementById("interviewType").value=i.interviewType||"Online";
 document.getElementById("interviewerName").value=i.interviewerName||"";
 document.getElementById("meetingLink").value=i.meetingLink||"";
 document.getElementById("interviewStatus").value=i.status||"SCHEDULED";
 document.getElementById("feedback").value=i.feedback||"";
 document.getElementById("interviewFormTitle").textContent="Edit Interview #"+id;
 window.scrollTo({top:0,behavior:"smooth"});
}
form.onsubmit=async e=>{
 e.preventDefault();
 const id=document.getElementById("interviewId").value;
 const payload={
  applicationId:Number(document.getElementById("applicationId").value),
  interviewDate:document.getElementById("interviewDate").value+":00",
  interviewType:document.getElementById("interviewType").value,
  interviewerName:document.getElementById("interviewerName").value.trim(),
  meetingLink:document.getElementById("meetingLink").value.trim(),
  status:document.getElementById("interviewStatus").value,
  feedback:document.getElementById("feedback").value.trim()
 };
 try{await api(id?`/interviews/${id}`:"/interviews",{method:id?"PUT":"POST",body:JSON.stringify(payload)});
 msg.textContent=id?"Interview updated.":"Interview scheduled.";
 clearInterview();await loadInterviews();}
 catch(err){msg.textContent="Could not save interview: "+err.message;}
};
async function deleteInterview(id){
 if(!confirm("Delete this interview?"))return;
 try{await api(`/interviews/${id}`,{method:"DELETE"});msg.textContent="Interview deleted.";await loadInterviews();}
 catch(e){msg.textContent="Delete failed: "+e.message;}
}
loadInterviews();
