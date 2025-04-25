package org.cloudbus.cloudsim.examples;

import java.text.DecimalFormat;
import java.util.*;
import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.provisioners.*;

public class FinTechOptimized {
    private static List<Cloudlet> cloudletList;
    private static List<Vm> vmlist;

    public static void main(String[] args) {
        Log.println("Starting FinTech OPTIMIZED Simulation...");
        try {
            CloudSim.init(1, Calendar.getInstance(), false);

            createDatacenter("DC_NYSE");
            createDatacenter("DC_London");
            createDatacenter("DC_Tokyo");
            createDatacenter("DC_Singapore");

            DatacenterBroker broker = new DatacenterBroker("FinTechBroker_Optimized");
            int brokerId = broker.getId();

            vmlist = createVMs(brokerId, 80);
            cloudletList = createCloudlets(brokerId, 5000);

            // OPTIMIZATION 1: Sort by cloudlet length ascending
            // VIP (length 10000) scheduled before Retail (length 40000)
            cloudletList.sort(Comparator.comparingLong(Cloudlet::getCloudletLength));

            broker.submitGuestList(vmlist);
            broker.submitCloudletList(cloudletList);

            CloudSim.startSimulation();
            List<Cloudlet> results = broker.getCloudletReceivedList();
            CloudSim.stopSimulation();

            printResults(results, "OPTIMIZED - Priority Sorted + Tiered VMs, 80 VMs");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static List<Vm> createVMs(int userId, int count) {
        List<Vm> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            // OPTIMIZATION 2: First 20 VMs = high-MIPS for VIP trades
            // Remaining 60 = standard MIPS for retail trades
            int mips = (i < 20) ? 500 : 250;
            list.add(new Vm(i, userId, mips, 1, 512, 1000, 10000, "Xen",
                new CloudletSchedulerSpaceShared()));
        }
        return list;
    }

    private static List<Cloudlet> createCloudlets(int userId, int count) {
        List<Cloudlet> list = new ArrayList<>();
        UtilizationModel um = new UtilizationModelFull();
        for (int i = 0; i < count; i++) {
            long length = (i < 1000) ? 10000 : 40000;
            Cloudlet c = new Cloudlet(i, length, 1, 300, 300, um, um, um);
            c.setUserId(userId);
            list.add(c);
        }
        return list;
    }

    private static Datacenter createDatacenter(String name) {
        List<Host> hostList = new ArrayList<>();
        int mips = 1000;
        for (int h = 0; h < 10; h++) {
            List<Pe> peList = new ArrayList<>();
            peList.add(new Pe(0, new PeProvisionerSimple(mips)));
            peList.add(new Pe(1, new PeProvisionerSimple(mips)));
            hostList.add(new Host(h,
                new RamProvisionerSimple(4096),
                new BwProvisionerSimple(10000),
                1000000, peList,
                new VmSchedulerTimeShared(peList)));
        }
        DatacenterCharacteristics ch = new DatacenterCharacteristics(
            "x86", "Linux", "Xen", hostList, 10.0, 3.0, 0.05, 0.1, 0.1);
        try {
            return new Datacenter(name, ch,
                new VmAllocationPolicySimple(hostList), new LinkedList<>(), 0);
        } catch (Exception e) { e.printStackTrace(); return null; }
    }

    private static String getPriorityLabel(int id) {
        return (id < 1000) ? "P1-VIP" : "P3-Retail";
    }

    private static void printResults(List<Cloudlet> list, String label) {
        DecimalFormat df = new DecimalFormat("###.##");
        Log.println("\n========== OUTPUT: " + label + " ==========");
        Log.println("CloudletID | STATUS | DC_ID | VM_ID | ExecTime | StartTime | FinishTime | Type");

        double totalTime = 0, maxTime = 0;
        int vipMet = 0, retailMet = 0, violations = 0;

        for (Cloudlet c : list) {
            if (c.getStatus() == Cloudlet.CloudletStatus.SUCCESS) {
                double exec = c.getActualCPUTime();
                int id = c.getCloudletId();
                totalTime += exec;
                if (exec > maxTime) maxTime = exec;
                if (id < 1000 && exec < 50) vipMet++;
                if (id >= 1000 && exec < 200) retailMet++;
                if (exec > 50) violations++;

                Log.println(id + " | SUCCESS | " +
                    c.getResourceId() + " | " + c.getGuestId() + " | " +
                    df.format(exec) + " | " +
                    df.format(c.getExecStartTime()) + " | " +
                    df.format(c.getExecFinishTime()) + " | " +
                    getPriorityLabel(id));
            }
        }
        Log.println("\n--- SUMMARY: " + label + " ---");
        Log.println("Total Cloudlets       : " + list.size());
        Log.println("Avg Exec Time         : " + df.format(totalTime / list.size()) + " s");
        Log.println("Max Exec Time         : " + df.format(maxTime) + " s");
        Log.println("VIP SLA Met  (<50s)   : " + vipMet + " / 1000");
        Log.println("Retail SLA Met(<200s) : " + retailMet + " / 4000");
        Log.println("SLA Violations (>50s) : " + violations);
        Log.println("Total Sim Time        : " + df.format(maxTime) + " s");
    }
}