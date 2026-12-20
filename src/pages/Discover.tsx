import {useState} from 'react';import {useSearchParams,Link} from 'react-router-dom';import {Plus,Search} from 'lucide-react';import {useStore} from '../store/useStore';import {groups,cities} from '../types';import {PageTitle,Button,DonorCard,RequestPreview,Empty} from '../components/common';import {donationOfferService} from '../services/donationOfferService';import {toast} from 'sonner';
import { day } from '../mocks/seedData';
import { AsyncButton, Avatar, BloodBadge } from '../components/common';
import { Dialog } from '../components/ui/dialog';
import type { User } from '../types';

export function Donors() {
  const { db, userId, switchRole } = useStore();
  const [params] = useSearchParams();
  const [query, setQuery] = useState(params.get('search') || '');
  const [group, setGroup] = useState(params.get('group') || '');
  const [city, setCity] = useState('');
  const [profile, setProfile] = useState<User | null>(null);
  const [limit, setLimit] = useState(30);
  const recipient = db.users.find(user => user.id === userId)?.role === 'recipient';
  const donors = new Map(db.users.filter(u => u.role === 'donor' && !u.disabled && u.available).map(u => [u.id, u]));
  const today = day();
  const offers = db.offers.filter(offer => {
    const donor = donors.get(offer.donorId);
    return donor && offer.status === 'Available' && offer.date >= today
      && donor.name.toLowerCase().includes(query.trim().toLowerCase())
      && (!group || offer.group === group) && (!city || offer.city === city);
  });
  return <>
    <PageTitle title="Find a donor" description="Browse open donation offers and request a time to coordinate." action={<Button asChild><Link to="/app/request/new"><Plus size={16}/> Create a request</Link></Button>}/>
    {!recipient && <div className="notice-box">Donation requests are sent from a recipient profile. <Button size="sm" onClick={() => switchRole('recipient')}>Switch to recipient demo</Button></div>}
    <div className="filter-bar panel">
      <div className="search-field"><Search size={16}/><input aria-label="Search donors" placeholder="Search a donor" value={query} onChange={e => setQuery(e.target.value)}/></div>
      <select aria-label="Blood group" value={group} onChange={e => setGroup(e.target.value)}><option value="">All blood groups</option>{groups.map(g => <option key={g}>{g}</option>)}</select>
      <select aria-label="City" value={city} onChange={e => setCity(e.target.value)}><option value="">All cities</option>{cities.map(c => <option key={c}>{c}</option>)}</select>
    </div>
    <p>{offers.length} open donation offers</p>
    <div className="cards-grid three">{offers.slice(0, limit).map(offer => {
      const donor = donors.get(offer.donorId)!;
      return <article key={offer.id} className="donor-card">
        <div className="donor-card-top"><Avatar user={donor} size={58}/><BloodBadge group={offer.group} large/></div>
        <h3>{donor.name}</h3><p>{offer.city} · {db.facilities.find(f => f.id === offer.facilityId)?.name}</p>
        <p>Available {offer.date} at {offer.time}</p>
        <div className="donor-actions"><Button variant="ghost" size="sm" onClick={() => setProfile(donor)}>View profile</Button>
        <AsyncButton disabled={!recipient} size="sm" action={() => donationOfferService.request(offer.id)} success="Request sent to the donor">Request</AsyncButton></div>
      </article>;
    })}</div>
    {offers.length > limit && <Button onClick={() => setLimit(limit + 30)}>Show more offers</Button>}
    {!offers.length && <Empty title="No open offers match" description="Try another filter or create a blood request."/>}
    <Dialog open={!!profile} onOpenChange={() => setProfile(null)} title={profile?.name || 'Donor profile'}>{profile && <p>{profile.city} · {profile.group} · {db.donations.filter(d => d.donorId === profile.id).length} confirmed demo donations</p>}</Dialog>
  </>;
}
export function Requests() {
  const {db,userId,switchRole} = useStore();
  const user = db.users.find(u => u.id === userId);
  return <>
    <PageTitle title="Blood requests" description="Respond to an active request for your demo donor’s blood group." action={<Button asChild><Link to="/app/request/new"><Plus size={16}/> Create a request</Link></Button>}/>
    {user?.role !== 'donor' && <Button onClick={() => switchRole('donor')}>Switch to donor demo</Button>}
    <div className="cards-grid three">{db.requests.filter(r => r.status === 'Active').map(r => {
      const responded = db.offers.some(o => o.donorId === userId && o.requestId === r.id && !['Cancelled','Declined','Expired'].includes(o.status));
      const reason = user?.role !== 'donor' ? 'Donor profile required' : responded ? 'Already connected' : user.group !== r.group ? 'Seeking ' + r.group + ' donors' : !user.available ? 'Your availability is off' : undefined;
      return <RequestPreview key={r.id} request={r} disabledReason={reason} onRespond={async () => {
        try {await donationOfferService.respond(r.id);toast.success('Response sent to the recipient')}
        catch(error){toast.error((error as Error).message)}
      }}/>;
    })}</div>
  </>;
}
