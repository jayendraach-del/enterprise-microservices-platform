package io.jayendra.platform.numberprinter;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class NumberPrinterApplication implements CommandLineRunner {

    public static void main(String[] args) {
        SpringApplication.run(NumberPrinterApplication.class, args);
    }

    @Override
    public void run(String... args) {
        for (int number = 1; number <= 10; number++) {
            System.out.println(number);
        }
    }
}
