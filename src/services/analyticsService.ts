import {api} from './mockServer';import {useStore} from '../store/useStore';
export const analyticsService={get:()=>api(()=>useStore.getState().db.analytics)};
export function downloadFile(content:string,name:string,type='application/json'){const url=URL.createObjectURL(new Blob([content],{type}));const a=document.createElement('a');a.href=url;a.download=name;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000)}
export function exportReport(){const db=useStore.getState().db;downloadFile('Month,Donations,Requests,Registrations\n'+db.analytics.map(m=>`${m.month},${m.donations},${m.requests},${m.registrations}`).join('\n'),'bloodlink-demo-report.csv','text/csv')}
