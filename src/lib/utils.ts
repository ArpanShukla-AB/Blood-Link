import {clsx,type ClassValue} from 'clsx';import {twMerge} from 'tailwind-merge';export const cn=(...inputs:ClassValue[])=>twMerge(clsx(inputs));
export const formatDate=(date:string)=>new Date(date).toLocaleDateString('en-IN',{day:'numeric',month:'short',year:'numeric'});
