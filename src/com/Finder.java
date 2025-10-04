package com;

import java.awt.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class Finder {
    Set<String> fileTypes;

    public Finder(String ...fileTypes) {
        this.fileTypes = Arrays.stream(fileTypes).map(String::toLowerCase).collect(Collectors.toSet());
    }

    public static void main(String[] args) throws IOException {
        PriorityQueue pq = new PriorityQueue((Comparator<Integer>) Comparator.reverseOrder());pq.poll();
        //Desktop.getDesktop().moveToTrash(new File("E:\\duplicate-finder.csv"));
        String rootFolder = args.length <= 0 ? "E:\\" : args[0];
        Finder finder = new Finder("mp3");
        List<Artifact> duplicates = finder.findArtifacts("E:\\");
        long totalSize = duplicates.stream().mapToLong(Artifact::getSize).sum();
        System.out.println(  (totalSize/(1024*1024)) + " mb");

        /*String tmpFile = rootFolder + File.separator + "duplicate-finder.csv";
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(tmpFile, true))) {
            duplicates.stream().sorted(Comparator.comparing(o -> o.getLocations().toString())).forEach(d -> {
                try {
                    writer.write(d +"\n");
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        }*/

        List<String> toBeDeleted = new ArrayList<>();
        Set<String> toBeDeletedFolders = new HashSet<>();
        try (Scanner reader = new Scanner(System.in)) {
            duplicates.stream().sorted(Comparator.comparing(o -> o.getLocations().toString())).forEach(d -> {

                System.out.println(d.getName());
                String[] locations = new String[0];
                locations = d.getLocations().toArray(locations);
                int choice = 0;
                StringBuilder sb = new StringBuilder();
                for (int i=0; i<locations.length; i++) {
                    String folder = finder.getFolder(locations[i]);
                    if (toBeDeletedFolders.contains(folder)) {
                        toBeDeleted.add(locations[i]);
                        finder.deleteFile(locations[i]);
                    } else {
                        sb.append((++choice) + "." + locations[i]).append(" ["+ new File(locations[i]).length() +"]").append("\n");
                    }
                }

                if (choice > 1) {
                    System.out.println(sb);
                    System.out.println("Enter  number to be saved: ");
                    int n = reader.nextInt();
                    if (n != -1) {
                        for (int i = 0; i < locations.length; i++) {
                            if (i != (n-1)) {
                                toBeDeleted.add(locations[i]);
                                toBeDeletedFolders.add(finder.getFolder(locations[i]));
                                finder.deleteFile(locations[i]);
                            }
                        }
                    }
                }
            });
        }
        System.out.println(toBeDeleted);
    }

    public List<Artifact> findArtifacts(String searchFolderRoot) {
        return findAllArtifacts(searchFolderRoot).stream().collect(Collectors.toMap(
                artifact -> artifact.getName() + "_" + artifact.getSize(),
                artifact -> artifact,
                (v1, v2) -> { v1.getLocations().addAll(v2.getLocations()); return v1; }))
                .values().stream()
                .filter(e -> e.getLocations().size() > 1)
                .collect(Collectors.toList());
    }

    public List<Artifact> findAllArtifacts(String searchFolderRoot) {
        File root = new File(searchFolderRoot);
        if (root.isDirectory()) {
            List<Artifact> artifacts = new ArrayList<>();
            File[] files = root.listFiles();
            if (files == null)
                return Collections.emptyList();

            for (File file : files) {
                if (file.isDirectory()) {
                    artifacts.addAll(findAllArtifacts(file.getAbsolutePath()));
                }

                String extn = getFileExtn(file.getAbsolutePath()).toLowerCase();
                if (fileTypes.contains(extn)) {
                    String artifactName = file.getName();
                    List<String> locations = new ArrayList<>();
                    locations.add(file.getAbsolutePath());
                    Artifact artifact = new Artifact(artifactName, locations, extn, file.length());
                    artifacts.add(artifact);
                }
            }

            return artifacts;
        }

        return Collections.emptyList();
    }

    String getFileExtn(String fileName) {
        int i = fileName.lastIndexOf('.');
        if (i > 0)
            return fileName.substring(i+1);

        return "";
    }

    String getFolder(String fileName) {
        int i = fileName.lastIndexOf(File.separator);
        if (i > 0)
            return fileName.substring(0, i);

        return "";
    }

    boolean deleteFile(String file) {
        try {
            return Desktop.getDesktop().moveToTrash(new File(file));
        } catch (Exception e) {
            return false;
        }
    }

    int getReaderInput() {
        System.out.println("Enter a number: ");
        try (Scanner reader = new Scanner(System.in)) {
            return reader.nextInt();
        }
    }

    static class Artifact {
        String name;
        TreeSet<String> locations;
        String extn;
        long size;

        public Artifact(String name, List<String> locations, String extn, long size) {
            this.name = name;
            this.locations = new TreeSet<>(locations);
            this.extn = extn;
            this.size = size;
        }

        public String getName() {
            return name;
        }

        public TreeSet<String> getLocations() {
            return locations;
        }

        public String getExtn() {
            return extn;
        }

        public long getSize() {
            return size;
        }

        /*@Override
        public String toString() {
            return "{" +
                    "name='" + name + '\'' +
                    ", locations=" + locations +
                    ", extn='" + extn + '\'' +
                    ", size=" + size/(1024*1024) + "mb" +
                    '}';
        }*/

        @Override
        public String toString() {
            return name + "," + extn + "," + (size/(1024*1024)) + "," + locations;
        }
    }
}
