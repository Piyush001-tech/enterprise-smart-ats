let candidates=[];
const list=document.getElementById("candidateList"),msg=document.getElementById("candidateMessage");
async function loadCandidates(){
 try{candidates=await api("/candidates");renderCandidates();}
 catch(e){msg.textContent="Could not load candidates: "+e.message;}
}
function renderCandidates(){
 const q=document.getElementById("candidateSearch").value.toLowerCase();
 const rows=candidates.filter(c=>[c.fullName,c.email,c.skills,c.education].join(" ").toLowerCase().includes(q));
 list.innerHTML=rows.length?rows.map(c=>`<article class="candidate-card">
 <h3>${esc(c.fullName)}</h3><span class="pill">Candidate #${c.id}</span>
 <p>${esc(c.email)}<br>${esc(c.phone||"Phone not provided")}<br>
 Education: ${esc(c.education||"Not provided")}<br>
 Experience: ${esc(c.experienceYears??"—")} years<br>
 Skills: ${esc(c.skills||"Not provided")}</p>
 <button class="btn small" data-resumes="${c.id}">View Resumes</button>
 </article>`).join(""):'<p class="muted">No candidates found.</p>';
 list.querySelectorAll("[data-resumes]").forEach(b=>b.onclick=()=>showResumes(+b.dataset.resumes));
}
async function showResumes(id){
 const c=candidates.find(x=>x.id===id);
 const panel=document.getElementById("resumePanel");
 panel.classList.remove("hidden");
 document.getElementById("resumeTitle").textContent="Resumes — "+(c?.fullName||"Candidate");
 const output=document.getElementById("resumeText");output.textContent="Loading resume details...";
 try{
  const resumes=await api(`/resumes/candidate/${id}`);
  if(!resumes.length){output.textContent="No resume uploaded.";return;}
  const parts=[];
  for(const r of resumes){
   parts.push(`RESUME: ${r.fileName||"Resume"} · Uploaded: ${dateText(r.uploadedAt)}\n\n${r.extractedText||"No extracted text available."}`);
  }
  output.textContent=parts.join("\n\n==============================\n\n");
  panel.scrollIntoView({behavior:"smooth"});
 }catch(e){output.textContent="Could not load resumes: "+e.message;}
}
document.getElementById("candidateSearch").oninput=renderCandidates;
document.getElementById("closeResume").onclick=()=>document.getElementById("resumePanel").classList.add("hidden");
loadCandidates();
