import { useStore, currentUser } from '../store/useStore';
import { stamp } from '../mocks/seedData';
import type { Database, Notice, Role } from '../types';
export const id=(prefix:string)=>`${prefix}-${crypto.randomUUID()}`;
export async function api<T>(operation:()=>T):Promise<T> {await new Promise(r=>setTimeout(r,300+Math.random()*500));if(useStore.getState().preferences.networkFailures&&Math.random()<0.15)throw new Error('Simulated connection interrupted. Please try again.');return operation()}
export function requireUser(roles?:Role[]) {const u=currentUser();if(!u)throw new Error('Please sign in to continue.');if(u.disabled)throw new Error('This demo account has been suspended.');if(roles&&!roles.includes(u.role))throw new Error(`Switch to a ${roles.join(' or ')} demo account to continue.`);return u;}
export function notify(db:Database,userId:string,title:string,body:string,type:Notice['type']='activity'){db.notifications.unshift({id:id('notice'),userId,title,body,type,created:stamp(),read:false})}
export function activity(db:Database,text:string,type='community'){db.activity.unshift({id:id('activity'),text,created:stamp(),type});db.activity=db.activity.slice(0,100)}
export function paginate<T>(items:T[],page=1,size=12){return {items:items.slice((page-1)*size,page*size),total:items.length,pages:Math.ceil(items.length/size)}}
