import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Building2, CalendarDays, Droplet } from 'lucide-react';
import { useStore } from '../store/useStore';
import { groups, cities, type Offer, type Appointment } from '../types';
import { PageTitle, AsyncButton, Button, Badge, Empty } from '../components/common';
import { Dialog } from '../components/ui/dialog';
import { BookingDialog } from '../components/Forms';
import { appointmentService } from '../services/appointmentService';
import { donationOfferService } from '../services/donationOfferService';
import { appointmentPdf } from '../utils/documents';
import { formatDate } from '../lib/utils';

export function Offers(){
  const {db,userId} = useStore();
  const own = db.offers.filter(o => o.donorId === userId || o.recipientId === userId);
  return <><PageTitle title="Donation offers" description="Review your connections and coordinate the next step."/>
    <div className="cards-grid three">{own.map(o => {
      const approver = o.initiator === 'recipient' ? o.donorId : o.recipientId;
      const partner = db.users.find(u => u.id === (o.donorId === userId ? o.recipientId : o.donorId));
      return <article className="donor-card" key={o.id}><Badge>{o.status}</Badge><h3>{o.group} · {o.city}</h3>
        <p>{partner?.name || 'Open to recipients'}</p><p>{db.facilities.find(f=>f.id===o.facilityId)?.name} · {formatDate(o.date)}</p>
        <div className="action-row">{o.status==='Requested' && userId===approver && <>{[true,false].map(yes=><AsyncButton key={String(yes)} variant={yes?'default':'outline'} action={()=>donationOfferService.decide(o.id,yes)} success={yes?'Offer accepted':'Offer declined'}>{yes?'Accept':'Decline'}</AsyncButton>)}</>}
        {o.status==='Accepted' && <Button asChild><Link to="/app/appointments">Book appointment</Link></Button>}
        {o.status==='Appointment Scheduled' && <Button asChild variant="outline"><Link to="/app/appointments">View appointment</Link></Button>}
        {o.donorId===userId && ['Available','Requested','Accepted'].includes(o.status) && <AsyncButton variant="outline" action={()=>donationOfferService.cancel(o.id)} success="Offer cancelled">Cancel offer</AsyncButton>}
        </div></article>
    })}</div>{!own.length && <Empty title="No donation offers yet" description="Connect with a donor or respond to a blood request to get started."/>}</>;
}

export function Appointments(){
  const {db,userId}=useStore(); const u=db.users.find(u=>u.id===userId)!;
  const [params]=useSearchParams();
  const [booking,setBooking]=useState<{offer:Offer;appointment?:Appointment}|null>(null);
  const records=db.appointments.filter(a=>[a.donorId,a.recipientId].includes(u.id)||u.role==='admin'||(u.role==='hospital'&&a.facilityId===u.facilityId));
  const ready=db.offers.filter(o=>o.status==='Accepted'&&[o.donorId,o.recipientId].includes(u.id));
  return <><PageTitle title="Appointments" description="Book accepted offers, manage visits, and download confirmations."/>
    {ready.length>0 && <section><h2>Ready to book</h2>{ready.map(o=><div className="work-row" key={o.id}><span>{o.group} · {db.users.find(u=>u.id===o.donorId)?.name} · {o.city}</span><Button onClick={()=>setBooking({offer:o})}>Schedule appointment</Button></div>)}</section>}
    <h2>Your appointments</h2>{records.map(a=>{
      const offer=db.offers.find(o=>o.id===a.offerId);
      return <article key={a.id} className="work-row"><div><Badge>{a.status}</Badge><h3>{db.facilities.find(f=>f.id===a.facilityId)?.name}</h3><p><CalendarDays size={15}/> {formatDate(a.date)} · {a.time} · {db.users.find(u=>u.id===a.donorId)?.name}</p></div>
        <div className="action-row">{a.status==='Scheduled' && <>{offer && [a.donorId,a.recipientId].includes(u.id) && <Button variant="outline" onClick={()=>setBooking({offer,appointment:a})}>Reschedule</Button>}
        {u.role==='hospital' && <AsyncButton action={()=>appointmentService.confirm(a.id)} success="Donation confirmed">Confirm donation</AsyncButton>}
        <AsyncButton variant="ghost" action={()=>appointmentService.cancel(a.id)} success="Appointment cancelled">Cancel visit</AsyncButton></>}
        {a.status!=='Cancelled' && <AsyncButton variant="outline" action={()=>appointmentPdf(a.id)}>Download PDF</AsyncButton>}</div></article>
    })}{!records.length && <Empty title="No appointments yet" description="An accepted donation offer can be booked here." action={<Button asChild><Link to="/app/offers">Review offers</Link></Button>}/>}
    {booking && <BookingDialog {...booking} preferredFacility={booking.appointment?.facilityId || params.get('facility') || undefined} onClose={()=>setBooking(null)}/>}</>;
}

export function Banks(){
  const {db,userId}=useStore();
  const [city,setCity]=useState('');const [search,setSearch]=useState('');const [kind,setKind]=useState('bank');const [detail,setDetail]=useState('');
  const list=db.facilities.filter(f=>f.kind===kind&&(!city||f.city===city)&&f.name.toLowerCase().includes(search.toLowerCase()));
  const f=db.facilities.find(f=>f.id===detail);
  const canSchedule=db.offers.some(o=>o.status==='Accepted'&&[o.donorId,o.recipientId].includes(userId||''));
  return <><PageTitle title="Blood banks & hospitals" description="Explore fictional facilities and their simulated inventory."/>
    <div className="filter-bar panel"><label>Facility name <input value={search} onChange={e=>setSearch(e.target.value)} /></label><select aria-label="Facility type" value={kind} onChange={e=>setKind(e.target.value)}><option value="bank">Blood banks</option><option value="hospital">Hospitals</option></select><select aria-label="City" value={city} onChange={e=>setCity(e.target.value)}><option value="">All cities</option>{cities.map(c=><option key={c}>{c}</option>)}</select></div>
    <div className="cards-grid three">{list.map(f=><article className="donor-card" key={f.id}><Building2/><h3>{f.name}</h3><p>{f.city} · {f.hours}</p><Button variant="outline" onClick={()=>setDetail(f.id)}>View inventory</Button></article>)}</div>{!list.length&&<Empty title="No facilities match" description="Try another city or facility name."/>}
    <Dialog open={!!f} onOpenChange={()=>setDetail('')} title={f?.name||'Inventory'} description="Simulated red cell inventory in units.">{f&&<><p>{f.city} · {f.hours}</p><div className="inventory">{groups.map(g=><div key={g}><Droplet size={15}/><strong>{g}</strong><span>{f.inventory[g]} units</span><progress value={f.inventory[g]} max={50}/></div>)}</div><Button asChild><Link to={canSchedule?'/app/appointments?facility='+f.id:'/app/offers'}>{canSchedule?'Schedule appointment':'Review offers to book'}</Link></Button></>}</Dialog></>;
}
