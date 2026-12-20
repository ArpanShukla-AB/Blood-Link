export const groups = ['A+','A−','B+','B−','AB+','AB−','O+','O−'] as const;
export type BloodGroup = typeof groups[number];
export const cities = ['Bengaluru','Mumbai','Delhi','Hyderabad','Chennai','Pune','Kanpur','Lucknow','Kolkata','Ahmedabad'];
export const states = ['Karnataka','Maharashtra','Delhi','Telangana','Tamil Nadu','Maharashtra','Uttar Pradesh','Uttar Pradesh','West Bengal','Gujarat'];
export const components = ['Red blood cells','Platelets','Plasma','Whole blood'] as const;
export type Role = 'donor'|'recipient'|'hospital'|'admin';
export interface User {id:string;name:string;email:string;password:string;role:Role;group:BloodGroup;city:string;available:boolean;facilityId:string;avatar:number;joined:string;disabled?:boolean;}
export interface Facility {id:string;name:string;city:string;kind:'hospital'|'bank';inventory:Record<BloodGroup,number>;hours:string;}
export interface BloodRequest {id:string;recipientId:string;group:BloodGroup;component:string;units:number;fulfilled:number;date:string;urgency:'Routine'|'Urgent'|'Critical';facilityId:string;city:string;state:string;contact:string;reference:string;description:string;notes:string;status:'Active'|'Fulfilled'|'Cancelled';created:string;}
export type OfferStatus = 'Available'|'Requested'|'Accepted'|'Appointment Scheduled'|'Completed'|'Cancelled'|'Expired'|'Declined';
export interface Offer {id:string;donorId:string;recipientId?:string;requestId?:string;group:BloodGroup;city:string;facilityId:string;date:string;time:string;duration:number;notes:string;status:OfferStatus;initiator:'donor'|'recipient';created:string;}
export interface Appointment {id:string;offerId:string;donorId:string;recipientId:string;facilityId:string;date:string;time:string;status:'Scheduled'|'Completed'|'Cancelled';created:string;}
export interface Donation {id:string;donorId:string;recipientId:string;appointmentId:string;facilityId:string;date:string;group:BloodGroup;}
export interface Notice {id:string;userId:string;title:string;body:string;read:boolean;type:'request'|'offer'|'appointment'|'message'|'donation'|'activity';created:string;}
export interface Message {id:string;senderId:string;text:string;created:string;}
export interface Conversation {id:string;offerId:string;members:string[];messages:Message[];blockedBy:string[];reportedBy:string[];readBy:string[];}
export interface Activity {id:string;text:string;created:string;type:string;}
export interface AnalyticsMonth {month:string;donations:number;requests:number;registrations:number;}
export interface Database {version:1;users:User[];facilities:Facility[];requests:BloodRequest[];offers:Offer[];appointments:Appointment[];donations:Donation[];notifications:Notice[];conversations:Conversation[];activity:Activity[];analytics:AnalyticsMonth[];}
export interface Preferences {theme:string;mode:'light'|'dark'|'system';motion:boolean;compact:boolean;alerts:Record<string,boolean>;simulation:'running'|'paused'|'stopped';speed:'slow'|'normal'|'fast';networkFailures:boolean;}
