import {beforeEach,afterEach,describe,expect,it,vi} from 'vitest';
import {useStore} from '../src/store/useStore';
import {donationOfferService} from '../src/services/donationOfferService';
import {appointmentService} from '../src/services/appointmentService';
import {day} from '../src/mocks/seedData';

async function run<T>(result:Promise<T>){
  const check=result.then(value=>({value}),error=>({error}));
  await vi.runAllTimersAsync();return check;
}
describe('coordination rules',()=>{
  beforeEach(()=>{useStore.getState().reset();vi.useFakeTimers()});
  afterEach(()=>vi.useRealTimers());
  it('keeps an offer pending until its receiving participant accepts',async()=>{
    const store=useStore.getState();store.switchRole('recipient');
    const offer=store.db.offers.find(o=>o.status==='Available')!;
    await run(donationOfferService.request(offer.id));
    expect(await run(donationOfferService.request(offer.id))).toHaveProperty('error');
    expect(await run(donationOfferService.decide(offer.id,true))).toHaveProperty('error');
    store.login(offer.donorId);
    const before=useStore.getState().db.donations.length;
    expect(await run(donationOfferService.decide(offer.id,true))).toHaveProperty('value');
    expect(useStore.getState().db.donations).toHaveLength(before);
    expect(await run(donationOfferService.decide(offer.id,true))).toHaveProperty('error');
    expect(await run(appointmentService.schedule(offer.id,offer.facilityId,day(12),'09:00'))).toHaveProperty('value');
    expect(await run(appointmentService.schedule(offer.id,offer.facilityId,day(12),'09:00'))).toHaveProperty('error');
  });
});
