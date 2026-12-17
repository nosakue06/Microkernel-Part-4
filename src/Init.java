public class Init extends UserProcess {

    public Init() {

        // it creates the UserProcess with the name "Init"
        super("Init");
    }

    @Override
    public void run() {


        /*
         * the Init is a UserProcess, so it must wait
         * until kernel schedules it for first time
         */
        acquire();

        /*
         * ask kernel to create the Console.
         *
         * PID 0 is a kernel
         *
         * data[0] contains process object that
         * kernel should register
         */
        Message createConsole = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new Console()
        );

        sendMessage(createConsole);

        /*
         * give scheduler an opportunity to check
         * whether Init's quantum has expired.
         */
        cooperate();

        /*
         * ask kernel to create HelloWorld
         */
        Message createHelloWorld = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new HelloWorld()
        );

        sendMessage(createHelloWorld);

        cooperate();

        /*
         * it asks kernel to create disk process
         *
         * disk is a UserProcess that simulates disk
         * using java's RandomAccessFile
         *
         * kernel will create PCB for Disk and
         * register it with MessageExchange
         */
        Message createDisk = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new Disk()
        );

        /*
         * it sends process creation request
         * to kernel (PID 0)
         */
        sendMessage(createDisk);

        /*
         * it gives scheduler an opportunity
         * to check whether Init's quantum expired
         */
        cooperate();

        /*
         * ask kernel to create GoodbyeWorld
         */
        Message createGoodbyeWorld = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new GoodbyeWorld()
        );

        sendMessage(createGoodbyeWorld);

        cooperate();

        /*
         * it asks kernel to create DiskTest
         *
         * DiskTest will send those requests to disk
         * and verify that reading returns same
         * data that was written
         */
        Message createDiskTest = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new DiskTest()
        );

        sendMessage(createDiskTest);

        cooperate();

        /*
         * creates FileSystem first
         */

        Message createFileSystem = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new FileSystem()
        );

        sendMessage(createFileSystem);

        cooperate();


        /*
         * it asks kernel to create FileSystemTest
         *
         * this process will test FileSystem using those messages
         */
        Message createFileSystemTest = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new FileSystemTest()
        );


        sendMessage(createFileSystemTest);

        cooperate();

        /*
         * creates second FileSystem test process
         *
         * it'll use a different current working directory
         */
        Message createFileSystemTest2 = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new FileSystemTest2()
        );

        sendMessage(createFileSystemTest2);

        cooperate();

        /*
         * create MemoryTest to verify memory
         * management system
         *
         * MemoryTest will:
         * 1. allocate a page
         * 2. store integer 42
         * 3. read integer back
         * 4. free allocation
         */
        Message createMemoryTest = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new MemoryTest()
        );

        /*
         * asks Kernel to register MemoryTest
         */
        sendMessage(createMemoryTest);

        /*
         * it gives the scheduler an opportunity
         * to check whether Init's quantum expired
         */
        cooperate();

        /*
         * it creates second memory-testing process
         *
         * this process will allocate two pages,
         * store values, read and free them
         */
        Message createMemoryTest2 = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new MemoryTest2()
        );

        sendMessage(createMemoryTest2);

        cooperate();

        /*
         * it creates process that deliberately attempts
         * invalid memory access
         */
        Message createMemoryViolationTest = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new MemoryViolationTest()
        );

        sendMessage(createMemoryViolationTest);

        cooperate();

        /*
         * it creates process that tests cache
         * eviction and dirty writeback
         */
        Message createCacheTest = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new CacheTest()
        );

        sendMessage(createCacheTest);

        cooperate();

        /*
         * it creates process to test
         * memory allocation after other
         * processes have released pages
         */
        Message createMemoryReuseTest = new Message(
                0,
                Kernel.KernelMessageType.createProcess.ordinal(),
                new MemoryReuseTest()
        );

        sendMessage(createMemoryReuseTest);

        cooperate();

        /*
         * Init has already finished creating those processes
         * it's responsible for. tell kernel that Init should
         * exit
         */
        Message exitMessage = new Message(
                0,
                Kernel.KernelMessageType.exit.ordinal()
        );

        sendMessage(exitMessage);
    }
}
