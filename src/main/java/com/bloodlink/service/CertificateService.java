package com.bloodlink.service;
import com.bloodlink.model.*;
import org.springframework.stereotype.Service;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import java.io.*;
@Service
public class CertificateService {
 public byte[] create(User donor,DonationRecord d,Hospital facility){
  try(PDDocument doc=new PDDocument();ByteArrayOutputStream out=new ByteArrayOutputStream()){
   PDPage page=new PDPage(PDRectangle.A4);doc.addPage(page);
   try(PDPageContentStream c=new PDPageContentStream(doc,page)){
    c.setStrokingColor(220,38,38);c.setLineWidth(3);c.addRect(30,30,535,780);c.stroke();
    line(c,"BloodLink",54,65,730,true);line(c,"DEMO CERTIFICATE",25,65,670,true);
    line(c,"Certificate of appreciation",20,65,610,false);
    line(c,ascii(donor.name),24,65,550,true);
    line(c,"Thank you for your voluntary donation.",15,65,490,false);
    line(c,"Date: "+ascii(d.date),14,65,430,false);
    line(c,"Facility: "+ascii(facility.name),14,65,400,false);
    line(c,"Reference: "+ascii(d.reference),14,65,370,false);
    line(c,"Educational demonstration only. No clinical certification.",11,65,90,false);
   }
   doc.save(out);return out.toByteArray();
  }catch(IOException e){throw new IllegalStateException("Certificate unavailable",e);}
 }
 private String ascii(String s){return s==null?"":s.replaceAll("[^\\x20-\\x7E]","?");}
 private void line(PDPageContentStream c,String text,int size,int x,int y,boolean bold)throws IOException{
  c.beginText();c.setFont(new PDType1Font(bold?Standard14Fonts.FontName.HELVETICA_BOLD:Standard14Fonts.FontName.HELVETICA),size);c.newLineAtOffset(x,y);c.showText(text);c.endText();
 }
}
