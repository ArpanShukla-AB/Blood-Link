package com.bloodlink.model;
public enum BloodGroup { A_POS, A_NEG, B_POS, B_NEG, AB_POS, AB_NEG, O_POS, O_NEG; public String label(){ return name().replace("_POS","+").replace("_NEG","−"); } }
