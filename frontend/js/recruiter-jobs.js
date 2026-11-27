const form=document.getElementById("jobForm"), table=document.getElementById("jobsTable"), msg=document.getElementById("jobMessage");
let jobs=[];
function clearJobForm(){form.reset();document.getElementById("jobId").value="";document.getElementById("minExperience").value=0;document.getElementById("jobFormTitle").textContent="Post a New Job";}
document.getElementById("cancelEdit").onclick=clearJobForm;
async function loadJobs(){
 try{
  jobs=await api("/jobs");
  renderJobs();
 }catch(e){msg.textContent="Could not load jobs: "+e.message;}
}
function renderJobs(){
 const q=document.getElementById("jobSearch").value.toLowerCase();
 const filter=document.getElementById("jobFilter").value;
 const rows=jobs.filter(j=>(filter==="ALL"||(filter==="ACTIVE"?j.active:j.active===false)) &&
  [j.title,j.location,j.requiredSkills].join(" ").toLowerCase().includes(q));
 table.innerHTML=rows.length?rows.map(j=>`<tr>
 <td><strong>${esc(j.title)}</strong><br><span class="muted">${esc(j.salaryRange||"")}</span></td>
 <td>${esc(j.location||"—")}</td><td>${esc(j.employmentType||"—")}</td>
 <td>${esc(j.minExperience??0)} years</td><td><span class="pill">${j.active?"ACTIVE":"INACTIVE"}</span></td>
 <td><button class="btn small secondary" data-edit="${j.id}">Edit</button>
 <button class="btn small" data-toggle="${j.id}">${j.active?"Deactivate":"Activate"}</button>
 <button class="btn small danger" data-delete="${j.id}">Delete</button></td></tr>`).join("")
 :'<tr><td colspan="6">No matching jobs found.</td></tr>';
 table.querySelectorAll("[data-edit]").forEach(b=>b.onclick=()=>editJob(+b.dataset.edit));
 table.querySelectorAll("[data-toggle]").forEach(b=>b.onclick=()=>toggleJob(+b.dataset.toggle));
 table.querySelectorAll("[data-delete]").forEach(b=>b.onclick=()=>deleteJob(+b.dataset.delete));
}
function editJob(id){
 const j=jobs.find(x=>x.id===id);if(!j)return;
 for(const key of ["title","location","employmentType","salaryRange","minExperience","requiredSkills","description"])
  document.getElementById(key).value=j[key]??"";
 document.getElementById("jobId").value=j.id;
 document.getElementById("jobFormTitle").textContent="Edit Job #"+id;
 window.scrollTo({top:0,behavior:"smooth"});
}
form.onsubmit=async e=>{
 e.preventDefault();
 const id=document.getElementById("jobId").value;
 const payload={
  title:document.getElementById("title").value.trim(),
  location:document.getElementById("location").value.trim(),
  employmentType:document.getElementById("employmentType").value,
  salaryRange:document.getElementById("salaryRange").value.trim(),
  minExperience:Number(document.getElementById("minExperience").value),
  requiredSkills:document.getElementById("requiredSkills").value.trim(),
  description:document.getElementById("description").value.trim(),
  active:id?(jobs.find(j=>j.id===Number(id))?.active??true):true
 };
 try{
  await api(id?`/jobs/${id}`:"/jobs",{method:id?"PUT":"POST",body:JSON.stringify(payload)});
  msg.textContent=id?"Job updated.":"Job posted successfully.";
  clearJobForm();await loadJobs();
 }catch(err){msg.textContent="Could not save job: "+err.message;}
};
async function toggleJob(id){
 const j=jobs.find(x=>x.id===id);if(!j)return;
 try{
  await api(`/jobs/${id}`,{method:"PUT",body:JSON.stringify({...j,active:!j.active})});
  msg.textContent="Job status updated.";await loadJobs();
 }catch(e){msg.textContent="Could not update job: "+e.message;}
}
async function deleteJob(id){
 if(!confirm("Delete this job? Jobs with existing applications may not be deletable."))return;
 try{await api(`/jobs/${id}`,{method:"DELETE"});msg.textContent="Job deleted.";await loadJobs();}
 catch(e){msg.textContent="Delete failed. This job may have applications linked to it. Deactivate it instead. "+e.message;}
}
document.getElementById("jobSearch").oninput=renderJobs;
document.getElementById("jobFilter").onchange=renderJobs;
loadJobs();
