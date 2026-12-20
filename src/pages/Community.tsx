import {useEffect,useState} from 'react';
import {Link} from 'react-router-dom';
import {Badge,Button,AsyncButton,Empty,PageTitle} from '../components/common';
import {useStore} from '../store/useStore';
import {notificationService} from '../services/notificationService';
import {messagingService} from '../services/messagingService';
import {certificate} from '../utils/documents';
import {formatDate} from '../lib/utils';

export function Notifications(){
  const {db,userId}=useStore(); const [filter,setFilter]=useState('All');const own=db.notifications.filter(n=>n.userId===userId);
  const list=own.filter(n=>filter==='All'||!n.read);
  return <><PageTitle title="Notifications" description="Updates about your requests, messages, and appointments." action={<AsyncButton disabled={!own.some(n=>!n.read)} action={()=>notificationService.read()}>Mark all as read</AsyncButton>}/>
    <label>Show <select aria-label="Notification filter" value={filter} onChange={e=>setFilter(e.target.value)}><option>All</option><option>Unread</option></select></label>
    {list.map(n=><article className="work-row" key={n.id}><div><Badge tone={n.read?'blue':'green'}>{n.read?'Read':'Unread'}</Badge><h3>{n.title}</h3><p>{n.body}</p><small>{formatDate(n.created)}</small></div><div className="action-row">{!n.read&&<AsyncButton variant="outline" action={()=>notificationService.read(n.id)}>Mark as read</AsyncButton>}<AsyncButton variant="ghost" action={()=>notificationService.remove(n.id)}>Delete</AsyncButton></div></article>)}{!list.length&&<Empty title="You’re all caught up" description="New updates will appear here."/>}</>;
}

export function Messages(){
  const {db,userId}=useStore();const [selected,setSelected]=useState('');const [draft,setDraft]=useState('');const [query,setQuery]=useState('');const [sending,setSending]=useState(false);
  const name=(id:string)=>db.users.find(u=>u.id===id)?.name||'Community member';
  const chats=db.conversations.filter(c=>c.members.includes(userId!)&&c.members.filter(id=>id!==userId).some(id=>name(id).toLowerCase().includes(query.toLowerCase())));
  const chat=chats.find(c=>c.id===selected)||chats[0];const peer=chat?.members.find(id=>id!==userId);
  useEffect(()=>{setDraft('');},[chat?.id,userId]);
  useEffect(()=>{if(chat&&!chat.readBy.includes(userId!)) messagingService.read(chat.id)},[chat,userId]);
  return <><PageTitle title="Messages" description="Coordinate with the participants in your accepted offers."/><label>Search conversations <input value={query} onChange={e=>setQuery(e.target.value)}/></label>
    {chat&&peer?<div className="chat-layout"><nav className="panel">{chats.map(c=><button key={c.id} aria-pressed={chat.id===c.id} onClick={()=>setSelected(c.id)}>{name(c.members.find(id=>id!==userId)!)} {!c.readBy.includes(userId!)?' •':''}</button>)}</nav><section className="panel form-panel"><h2>{name(peer)}</h2><div className="action-row"><AsyncButton variant="ghost" action={()=>messagingService.block(chat.id)}>{chat.blockedBy.includes(userId!)?'Unblock':'Block'}</AsyncButton><AsyncButton variant="ghost" disabled={chat.reportedBy.includes(userId!)} action={()=>messagingService.report(chat.id)} success="Report recorded">Report</AsyncButton></div>
    {chat.messages.map(m=><div key={m.id} className="chat-bubble"><strong>{m.senderId===userId?'You':name(m.senderId)}</strong><p>{m.text}</p><small>{new Date(m.created).toLocaleString()}</small></div>)}
    {chat.blockedBy.length?<p>Messaging is blocked in this conversation.</p>:<><label>Message<textarea maxLength={1000} value={draft} onChange={e=>setDraft(e.target.value)}/></label><AsyncButton disabled={!draft.trim()||sending} action={async()=>{setSending(true);try{await messagingService.send(chat.id,draft);setDraft('');await messagingService.reply(chat.id,peer)}finally{setSending(false)}}}>{sending?'Sending…':'Send message'}</AsyncButton></>}</section></div>:<Empty title="No matching conversations" description="Accept a donation offer to start coordinating." action={<Button asChild><Link to="/app/offers">View offers</Link></Button>}/>}</>;
}

export function History({achievements=false}:{achievements?:boolean}){
  const {db,userId}=useStore();const user=db.users.find(u=>u.id===userId)!;
  const records=db.donations.filter(d=>d.donorId===userId||d.recipientId===userId||user.role==='admin'||(user.role==='hospital'&&user.facilityId===d.facilityId));
  if(achievements){const donated=records.filter(d=>d.donorId===userId).length;const participated=db.offers.some(o=>[o.donorId,o.recipientId].includes(userId!));return <><PageTitle title="Achievements" description="Milestones from your participation in the demo."/><div className="cards-grid three">{[['Community member',true],['Community contributor',participated],['First confirmed donation',donated>0]].map(([label,earned])=><div className="donor-card" key={String(label)}><Badge tone={earned?'green':'amber'}>{earned?'Earned':'In progress'}</Badge><h3>{label}</h3></div>)}</div></>}
  return <><PageTitle title="Donation history" description={records.length+' confirmed demo donations'}/>{records.map(d=><div key={d.id} className="work-row"><div><Badge>Confirmed</Badge><h3>{d.group} · {db.facilities.find(f=>f.id===d.facilityId)?.name}</h3><p>{formatDate(d.date)} · {db.users.find(u=>u.id===d.donorId)?.name}</p></div><AsyncButton variant="outline" action={()=>certificate(d.id)}>Download certificate</AsyncButton></div>)}{!records.length&&<Empty title="No confirmed donations yet" description="A donation appears here once the assigned hospital confirms it."/>}</>;
}
