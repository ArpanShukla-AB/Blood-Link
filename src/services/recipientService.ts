import {api,requireUser} from './mockServer';import {useStore} from '../store/useStore';
export const recipientService={overview:()=>api(()=>{const u=requireUser();const db=useStore.getState().db;return {requests:db.requests.filter(r=>r.recipientId===u.id),offers:db.offers.filter(o=>o.recipientId===u.id),appointments:db.appointments.filter(a=>a.recipientId===u.id)}})};
