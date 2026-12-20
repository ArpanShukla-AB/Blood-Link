package com.bloodlink.service;
import com.bloodlink.model.Store;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.nio.file.*;
import java.io.IOException;
@Service
public class FileStorageService {
 private final ObjectMapper mapper;
 private final Path file;
 public FileStorageService(ObjectMapper mapper,@Value("${bloodlink.data}") String dir){this.mapper=mapper; file=Path.of(dir,"bloodlink.json");}
 public Store load() {
  try {return Files.exists(file)?mapper.readValue(file.toFile(),Store.class):null;}
  catch(IOException e){throw new IllegalStateException("Cannot read BloodLink data",e);}
 }
 public void save(Store store){
  try {Files.createDirectories(file.toAbsolutePath().getParent()); Path tmp=file.resolveSibling("bloodlink.tmp");
   mapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(),store);
   Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
  } catch(IOException e){throw new IllegalStateException("Cannot persist BloodLink data",e);}
 }
}
