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
       /* for (int number = 1; number <= 10; number++) {
            System.out.println(number);
        }*/

        int n = 5;


        int width = 2 * n -1;
        for (int i =0;i <n * width;i++) {


            int row = i / width;
            int col = i % width;

            if(col >= n - row -1 && col <= n + row - 1) {
                System.out.print("*");
            } else {
                System.out.print(" ");
            }

            if(col == width - 1) {
                System.out.println();
            }


        }

    }
}
