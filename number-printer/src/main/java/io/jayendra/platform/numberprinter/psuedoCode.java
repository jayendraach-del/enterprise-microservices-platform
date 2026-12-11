package io.jayendra.platform.numberprinter;

public class psuedoCode {

   /* Write a function that takes in a non-empty array of distinct integers and an integer representing a target sum. The function should find all quadraplets in the array that sum up to the target sum and return a two- dimensional array of all these quadraplets in no particular order.

    If no four numbers sum up to the target sum, the function should return an empty array.

##### Sample Input
    array = [7, 6, 4, -1, 1, 2]
    targetSum = 16

            ##### Sampe Output
[[7, 6, 4, -1], [7, 6, 1, 2]]



    fournumbersum(array, targetsum) :

    sort array in asecending order

            result = empty list

for i = 0 to array.length -1
            for j = i+ 1 to array.length - 3
    left = j + 1
    right = array.length - 1

            while left < right
    currentsum array[i] + aray[j] + array[left] + array[right]

            if currentsum == targetsum

    add [array[i], array[j], array[left], array[right]] to result

    left = lef + 1
    right = right - 1
            else if currentsum < targetsum

            left = left + 1
			else
    right = right - 1

            return result */

}
