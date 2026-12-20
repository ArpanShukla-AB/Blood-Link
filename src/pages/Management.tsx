import { useEffect, useState } from 'react';
import { ResponsiveContainer, AreaChart, Area, CartesianGrid, XAxis, YAxis, Tooltip, Legend } from 'recharts';
import { PageTitle, Button, AsyncButton, Empty } from '../components/common';
import { useStore } from '../store/useStore';
import { groups, cities, type BloodGroup, type Preferences } from '../types';
import { donorService } from '../services/donorService';
import { simulationService } from '../services/simulationService';
import { exportReport, downloadFile } from '../services/analyticsService';
import { Dialog } from '../components/ui/dialog';

export function Analytics(){
  const {db,userId,transaction}=useStore();const [metric,setMetric]=useState('donations');
  const kpis=[['Registered donors',db.users.filter(u=>u.role==='donor').length],['Available donors',db.users.filter(u=>u.role==='donor'&&u.available).length],['Active requests',db.requests.filter(r=>r.status==='Active').length],['Confirmed donations',db.donations.length],['Scheduled appointments',db.appointments.filter(a=>a.status==='Scheduled').length],['Participating facilities',db.facilities.length]];
  const reports=db.conversations.filter(c=>c.reportedBy.length);
  return <><PageTitle title="Community analytics" description="Current totals and twelve months of fictional historical activity." action={<Button onClick={exportReport}>Export monthly CSV</Button>}/>
    <div className="analytics-kpis">{kpis.map(([label,count])=><article className="stat-card panel" key={label}><span>{label}</span><strong>{count}</strong></article>)}</div>
    <section className="panel form-panel"><h2>Monthly activity</h2><label>Metric<select value={metric} onChange={e=>setMetric(e.target.value)}><option value="donations">Donations</option><option value="requests">Blood requests</option><option value="registrations">Registrations</option></select></label>
      <ResponsiveContainer width="100%" height={275}><AreaChart data={db.analytics}><CartesianGrid strokeDasharray="3 3"/><XAxis dataKey="month"/><YAxis/><Tooltip/><Legend/><Area dataKey={metric} stroke="#bd4959" fill="#f4bec4" isAnimationActive={false}/></AreaChart></ResponsiveContainer>
    </section><h2>Recent community activity</h2>{db.activity.slice(0,10).map(a=><div className="work-row" key={a.id}><span>{a.text}</span><small>{new Date(a.created).toLocaleString()}</small></div>)}
    {db.users.find(u=>u.id===userId)?.role==='admin'&&<><h2>Reported conversations</h2>{reports.length?reports.map(c=><div className="work-row" key={c.id}><span>{c.members.map(id=>db.users.find(u=>u.id===id)?.name).join(' & ')} · {c.reportedBy.length} report(s)</span><Button onClick={()=>transaction(db=>{db.conversations.find(x=>x.id===c.id)!.reportedBy=[]})}>Mark reviewed</Button></div>):<Empty title="No open reports" description="Reports from participants appear here."/>}</>}
  </>;
}

const accents:Record<string,string>={crimson:'#bb3946',aurora:'#6548aa',midnight:'#4a478e',emerald:'#227455',sunset:'#a74a28'};
export function Appearance(){
  const p=useStore(s=>s.preferences);
  useEffect(()=>{
    const root=document.documentElement;
    const media=window.matchMedia('(prefers-color-scheme: dark)');
    const apply=()=>{root.dataset.mode=p.mode==='system'?(media.matches?'dark':'light'):p.mode;root.style.setProperty('--action-color',accents[p.theme]);root.dataset.compact=String(p.compact);root.dataset.motion=String(p.motion)};
    apply();media.addEventListener('change',apply);return ()=>media.removeEventListener('change',apply);
  },[p]);return null;
}

export function Settings(){
  const {db,userId,preferences:p,setPreference,reset,login}=useStore();const user=db.users.find(u=>u.id===userId)!;
  const [name,setName]=useState(user.name);const [group,setGroup]=useState<BloodGroup>(user.group);const [city,setCity]=useState(user.city);const [facility,setFacility]=useState(user.facilityId);const [available,setAvailable]=useState(user.available);const [confirm,setConfirm]=useState(false);const [account,setAccount]=useState(user.id);
  return <><PageTitle title="Settings" description="Manage your profile, appearance, and local demo."/><div className="settings-grid"><section className="panel form-panel"><h2>Your profile</h2>
    <label>Display name<input value={name} onChange={e=>setName(e.target.value)}/></label><label>Blood group<select value={group} onChange={e=>setGroup(e.target.value as BloodGroup)}>{groups.map(g=><option key={g}>{g}</option>)}</select></label>
    <label>City<select value={city} onChange={e=>{const value=e.target.value;setCity(value);setFacility(db.facilities.find(f=>f.city===value)!.id)}}>{cities.map(c=><option key={c}>{c}</option>)}</select></label>
    <label>Facility<select value={facility} onChange={e=>setFacility(e.target.value)}>{db.facilities.filter(f=>f.city===city).map(f=><option key={f.id} value={f.id}>{f.name}</option>)}</select></label>
    {user.role==='donor'&&<label className="checkbox-label"><input type="checkbox" checked={available} onChange={e=>setAvailable(e.target.checked)}/>Available to donate</label>}
    <AsyncButton action={()=>donorService.update({name:name.trim(),city,group,facilityId:facility,available})} success="Profile saved">Save profile</AsyncButton>
    </section><section className="panel form-panel"><h2>Appearance and alerts</h2>
      <label>Color theme<select value={p.theme} onChange={e=>setPreference({theme:e.target.value})}>{Object.keys(accents).map(key=><option value={key} key={key}>{key}</option>)}</select></label>
      <label>Display mode<select value={p.mode} onChange={e=>setPreference({mode:e.target.value as Preferences['mode']})}>{['light','dark','system'].map(key=><option key={key}>{key}</option>)}</select></label>
      <label className="checkbox-label"><input type="checkbox" checked={p.compact} onChange={e=>setPreference({compact:e.target.checked})}/>Compact workspace</label>
      <label className="checkbox-label"><input type="checkbox" checked={p.motion} onChange={e=>setPreference({motion:e.target.checked})}/>Animations</label>
      <h3>Bell alerts</h3>{Object.keys(p.alerts).map(type=><label key={type} className="checkbox-label"><input type="checkbox" checked={p.alerts[type]} onChange={e=>setPreference({alerts:{...p.alerts,[type]:e.target.checked}})}/>{type}</label>)}
    </section><section className="panel form-panel"><h2>Live demo activity</h2><label>Simulation<select value={p.simulation} onChange={e=>setPreference({simulation:e.target.value as Preferences['simulation']})}>{['running','paused','stopped'].map(key=><option key={key}>{key}</option>)}</select></label>
    <label>Speed<select value={p.speed} onChange={e=>setPreference({speed:e.target.value as Preferences['speed']})}>{['slow','normal','fast'].map(key=><option key={key}>{key}</option>)}</select></label>
    <AsyncButton action={()=>simulationService.generate()} success="Demo event added">Generate event</AsyncButton><p aria-live="polite">{db.activity[0]?.text}</p></section>
    <section className="panel form-panel"><h2>Demo workspace</h2><label>Explore a participant’s view<select value={account} onChange={e=>setAccount(e.target.value)}>{db.users.filter(u=>!u.disabled).map(u=><option value={u.id} key={u.id}>{u.name} · {u.role}</option>)}</select></label><Button disabled={account===user.id} onClick={()=>login(account)}>Switch demo account</Button><p>All records are fictional and stored in this browser.</p><div className="action-row"><Button variant="outline" onClick={()=>downloadFile(JSON.stringify(db,null,2),'bloodlink-demo.json')}>Export data</Button><Button variant="ghost" onClick={()=>setConfirm(true)}>Reset demo data</Button></div></section></div>
    <Dialog open={confirm} onOpenChange={setConfirm} title="Reset this browser’s demo?" description="This removes your local profiles, messages and bookings and restores the original fictional records."><div className="action-row"><Button variant="outline" onClick={()=>setConfirm(false)}>Keep my data</Button><Button onClick={()=>reset()}>Reset and sign out</Button></div></Dialog></>;
}
