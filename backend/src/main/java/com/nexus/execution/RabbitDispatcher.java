package com.nexus.execution;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Profile "rabbit": durable queue; permanently failed runs land in the Dead Letter Queue. */
@Configuration
@Profile("rabbit")
public class RabbitDispatcher {
    static final String QUEUE = "nexus.executions";
    static final String DEAD_LETTER_QUEUE = "nexus.executions.dlq";

    @Bean
    Queue executionQueue() {
        return QueueBuilder.durable(QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(DEAD_LETTER_QUEUE)
                .build();
    }

    @Bean
    Queue deadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
    }

    @Bean
    Dispatcher dispatcher(RabbitTemplate rabbit) {
        return id -> rabbit.convertAndSend(QUEUE, String.valueOf(id));
    }

    @Bean
    Worker worker(ExecutionRunner runner) {
        return new Worker(runner);
    }

    static class Worker {
        private final ExecutionRunner runner;

        Worker(ExecutionRunner runner) { this.runner = runner; }

        @RabbitListener(queues = QUEUE)
        public void consume(String id) {
            if (!runner.run(Long.valueOf(id))) {
                throw new AmqpRejectAndDontRequeueException("Execution " + id + " failed permanently");
            }
        }
    }
}
