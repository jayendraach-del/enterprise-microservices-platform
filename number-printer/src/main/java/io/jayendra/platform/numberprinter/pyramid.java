package io.jayendra.platform.numberprinter;

public class pyramid {
/*
# Rolling Counter with Reset Rule
# Given a list of integers:
# * If the number is even, add it to a running count
# * If odd, reset count = Return the maximum value of count at any point.

# Input: [2, 4, 1, 6, 8]
# Steps:
# 2 → count = 2
# 4 → count = 6
# 1 → reset → 0
# 6 → 6
# 8 → 14
*/

    public class Main {
        public static void main(String[] args) {
/*
    int[] arr = {2,4,1,6,8};

    int count = 0;

    int maxCount = 0;

    for(int num : arr) {
      if(num %2 == 0) {
        count += num;
      } else {
        count = 0;
      }

      maxCount = Math.max(maxCount, count);
    }

    System.out.println("Maximum count:" + maxCount);

*/

/*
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

   */
        }
    }

}
