package com.giggle.llm_orchestration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
@EnableAspectJAutoProxy
public class LlmOrchestrationApplication {

	public static void main(String[] args) {
		SpringApplication.run(LlmOrchestrationApplication.class, args);
	}

}
