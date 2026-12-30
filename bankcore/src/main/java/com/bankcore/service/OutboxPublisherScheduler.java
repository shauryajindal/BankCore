package com.bankcore.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "bankcore.outbox.publisher-enabled",
        havingValue = "true"
)
public class OutboxPublisherScheduler {

    private final OutboxPublisherWorker worker;

    @Scheduled(
            fixedDelayString = "${bankcore.outbox.poll-delay-ms:1000}",
            initialDelay = 5000
    )
    public void publishReadyEvents(){

        try{
            for(int i=0;i<20;i++){
                if(Thread.currentThread().isInterrupted()
                || !worker.publishNext()){
                    break;
                }
            }
        }catch(RuntimeException ex){
            log.error("Outbox publisher cycle failed",ex);
        }
    }
}
