package com.mineways.workflow;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.mineways.ChunkerConverter;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.ZipFile;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class WorkflowRunTest {
    @Rule public final TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void duplicateArchiveNamesKeepTheirExtensionsAndDirectory() {
        Set<String> names = new HashSet<>();
        assertEquals("files/sample.webp", WorkflowRun.uniqueName(names, "files/sample.webp"));
        assertEquals("files/Sample (2).WEBP", WorkflowRun.uniqueName(names, "files/Sample.WEBP"));
        assertEquals("files/sample (3).webp", WorkflowRun.uniqueName(names, "files/sample.webp"));
        assertEquals("files.with.dot/plain", WorkflowRun.uniqueName(names, "files.with.dot/plain"));
        assertEquals("files.with.dot/plain (2)", WorkflowRun.uniqueName(names, "files.with.dot/plain"));
    }

    @Test
    public void canceledArchiveCanBeRetriedIncludingModelSidecar() throws IOException {
        File root = temporary.getRoot();
        File zip = new File(root, "result.zip");
        byte[] obj = {1, 2, 3};
        byte[] mtl = {4, 5, 6};
        Files.write(new File(root, "asset").toPath(), obj);
        Files.write(new File(root, "sidecar").toPath(), mtl);
        String modelPath = "models/2-1/模型.obj";
        String materialPath = "models/2-1/模型.mtl";
        List<WorkflowRun.Asset> assets = Arrays.asList(
                new WorkflowRun.Asset("asset", modelPath), new WorkflowRun.Asset("sidecar", materialPath));
        AtomicInteger checks = new AtomicInteger();
        try {
            WorkflowRun.writeArchive(root, zip, assets, () -> {
                if (checks.incrementAndGet() == 3) throw new CancellationException();
            }, (index, name) -> { });
            fail("Expected archive cancellation");
        } catch (CancellationException expected) {
            assertFalse(zip.exists());
            assertFalse(new File(root, "result.tmp").exists());
        }
        WorkflowRun.writeArchive(root, zip, assets, () -> { }, (index, name) -> { });
        try (ZipFile archive = new ZipFile(zip)) {
            assertEquals(2, archive.size());
            try (InputStream content = archive.getInputStream(archive.getEntry(modelPath));
                 InputStream material = archive.getInputStream(archive.getEntry(materialPath))) {
                assertArrayEquals(obj, content.readAllBytes());
                assertArrayEquals(mtl, material.readAllBytes());
            }
        }
    }

    @Test
    public void workflowExportsPrismaModelAndItsMaterial() throws Exception {
        File source = temporary.newFile("scene.prisma");
        try (InputStream fixture = getClass().getResourceAsStream("/p3d/sample-project.prisma")) {
            Files.copy(fixture, source.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        File output = temporary.newFolder("model");
        WorkflowConversions.p3d(source, output, "scene", 0, () -> { });
        String obj = new String(Files.readAllBytes(output.toPath().resolve("model.obj")), StandardCharsets.UTF_8);
        assertTrue(obj.contains("mtllib model.mtl"));
        assertTrue(Files.size(output.toPath().resolve("model.mtl")) > 0);
    }

    @Test
    public void wrappedWorldArchiveIsPreparedForSupportedWriters() throws IOException {
        Path archive = temporary.getRoot().toPath().resolve("world.mcworld");
        byte[] data = {1, 2, 3};
        try (ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(archive))) {
            for (String name : Arrays.asList("world/level.dat", "world/db/CURRENT", "README.txt")) {
                output.putNextEntry(new ZipEntry(name));
                output.write(data);
                output.closeEntry();
            }
        }
        Path folder = temporary.getRoot().toPath().resolve("extracted");
        try (ZipFile input = new ZipFile(archive.toFile())) {
            assertTrue(WorkflowConversions.unpackWorld(input, folder, () -> { }));
        }
        assertArrayEquals(data, Files.readAllBytes(folder.resolve("level.dat")));
        assertArrayEquals(data, Files.readAllBytes(folder.resolve("db/CURRENT")));
        assertFalse(Files.exists(folder.resolve("README.txt")));
        Set<String> writers = new HashSet<>();
        for (ChunkerConverter.OutputFormat format : ChunkerConverter.listOutputFormats()) writers.add(format.id);
        for (int option = 0; option < WorkflowStep.Kind.WORLD.options.length; option++) {
            assertTrue(writers.contains(new WorkflowStep(WorkflowStep.Kind.WORLD, option, 90).worldFormat()));
        }
    }
}
