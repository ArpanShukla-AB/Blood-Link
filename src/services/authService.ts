import {z} from 'zod';
import {api,id} from './mockServer';
import {useStore} from '../store/useStore';
import {day} from '../mocks/seedData';
import {groups} from '../types';
export const registrationSchema=z.object({name:z.string().trim().min(2,'Enter your full name'),email:z.email('Enter a valid email'),password:z.string().min(8,'Use at least 8 characters'),role:z.enum(['donor','recipient','hospital']),group:z.enum(groups),city:z.string().min(1)});
export const authService={login:(email:string,password:string)=>api(()=>{const s=useStore.getState();const u=s.db.users.find(u=>u.email.toLowerCase()===email.toLowerCase()&&u.password===password&&!u.disabled);if(!u)throw new Error('Email or password is incorrect. Try a demo account.');s.login(u.id);return u}),register:(input:z.infer<typeof registrationSchema>)=>api(()=>{const data=registrationSchema.parse(input);const s=useStore.getState();if(s.db.users.some(u=>u.email.toLowerCase()===data.email.toLowerCase()))throw new Error('This email already has a demo account.');const user={...data,id:id('user'),avatar:s.db.users.length,available:true,joined:day(),facilityId:s.db.facilities.find(f=>f.city===data.city)!.id};s.transaction(db=>db.users.push(user));s.login(user.id);return user}),logout:()=>useStore.getState().login(null)};
