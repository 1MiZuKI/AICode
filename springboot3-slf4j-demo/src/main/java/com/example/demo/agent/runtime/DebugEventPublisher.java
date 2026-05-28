package com.example.demo.agent.runtime;

import com.example.demo.agent.model.DebugEvent;

@FunctionalInterface
public interface DebugEventPublisher {

    void publish(DebugEvent event);
}
