import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import { seedData } from '../mocks/seedData';
import type { Database, Preferences, Role } from '../types';
export const defaultPreferences:Preferences={theme:'crimson',mode:'light',motion:true,compact:false,alerts:{request:true,offer:true,appointment:true,message:true},simulation:'paused',speed:'normal',networkFailures:false};
interface AppStore {db:Database;userId:string|null;preferences:Preferences;saved:string[];transaction:(fn:(db:Database)=>void)=>void;login:(id:string|null)=>void;switchRole:(role:Role)=>void;setPreference:(p:Partial<Preferences>)=>void;toggleSaved:(id:string)=>void;reset:()=>void;importData:(db:Database)=>void;}
export const useStore=create<AppStore>()(persist((set)=>({db:seedData(),userId:null,preferences:defaultPreferences,saved:[],transaction:fn=>set(state=>{const db=structuredClone(state.db);fn(db);return {db}}),login:userId=>set({userId}),switchRole:role=>set(state=>({userId:state.db.users.find(u=>u.email===`${role}@bloodlink.demo`)?.id||null})),setPreference:p=>set(s=>({preferences:{...s.preferences,...p}})),toggleSaved:id=>set(s=>({saved:s.saved.includes(id)?s.saved.filter(x=>x!==id):[...s.saved,id]})),reset:()=>set({db:seedData(),userId:null,saved:[],preferences:defaultPreferences}),importData:db=>set({db,userId:null,saved:[]})}),{name:'bloodlink-v1',version:1}));
export const currentUser=()=>{const s=useStore.getState();return s.db.users.find(u=>u.id===s.userId)};
