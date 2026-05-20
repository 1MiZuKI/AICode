public class BinarySearch {
    /**
     * 在有序数组中执行二分查找
     * @param nums 升序数组
     * @param target 目标值
     * @return 找到则返回索引，否则返回 -1
     */
    public static int binarySearch(int[] nums, int target) {
        int left = 0;
        int right = nums.length - 1;

        while (left <= right) {
            int mid = left + (right - left) / 2;
            if (nums[mid] == target) {
                return mid;
            } else if (nums[mid] < target) {
                left = mid + 1;
            } else {
                right = mid - 1;
            }
        }
        return -1;
    }

    public static void main(String[] args) {
        int[] nums = {1, 3, 5, 7, 9, 11, 13};
        int target = 7;

        int index = binarySearch(nums, target);
        if (index != -1) {
            System.out.println("找到目标值，索引为: " + index);
        } else {
            System.out.println("未找到目标值");
        }
    }
}
