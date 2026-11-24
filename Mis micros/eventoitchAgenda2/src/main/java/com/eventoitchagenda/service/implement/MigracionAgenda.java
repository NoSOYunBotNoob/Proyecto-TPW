package com.eventoitchagenda.service.implement;
import org.springframework.stereotype.Component;
import org.springframework.boot.*;
import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor
public class MigracionAgenda implements ApplicationRunner {
 private final AgendaServiceImp service;
 public void run(ApplicationArguments args){service.migrarSesiones();}
}
