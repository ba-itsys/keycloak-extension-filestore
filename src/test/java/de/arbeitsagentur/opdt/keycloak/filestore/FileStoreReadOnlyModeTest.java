/*
 * Copyright 2024. IT-Systemhaus der Bundesagentur fuer Arbeit
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 */

package de.arbeitsagentur.opdt.keycloak.filestore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.arbeitsagentur.opdt.keycloak.filestore.realm.FileRealmEntity;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileStoreReadOnlyModeTest {

    private static final String CONFIG_PREFIX = "keycloak.mapStorage.file.";
    private static final String READ_ONLY_PROPERTY = CONFIG_PREFIX + "read-only";
    private static final String DIRECTORY_PROPERTY = CONFIG_PREFIX + "dir";

    @TempDir
    Path filestoreRoot;

    @BeforeEach
    void setUp() {
        System.setProperty(DIRECTORY_PROPERTY, filestoreRoot.toString());
        System.clearProperty(READ_ONLY_PROPERTY);
        EntityStore.reset();
    }

    @AfterEach
    void tearDown() {
        EntityStore.reset();
        System.clearProperty(READ_ONLY_PROPERTY);
        System.clearProperty(DIRECTORY_PROPERTY);
    }

    @Test
    void whenReadOnlyIsNotConfigured_thenWritesAndDeletesAreRejected() throws IOException {
        assertReadOnlyMutationsAreRejected();
    }

    @Test
    void whenReadOnlyIsEnabled_thenWritesAndDeletesAreRejected() throws IOException {
        System.setProperty(READ_ONLY_PROPERTY, "true");
        assertReadOnlyMutationsAreRejected();
    }

    private void assertReadOnlyMutationsAreRejected() throws IOException {
        Path newFile = filestoreRoot.resolve("write-attempt.yaml");
        Path existingFile = filestoreRoot.resolve("existing.yaml");
        EntityIO.writeToFile(new FileRealmEntity(), existingFile);
        String originalContent = Files.readString(existingFile);

        assertThatThrownBy(() -> EntityStore.write(newFile, new FileRealmEntity()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("read only");
        assertThat(newFile).doesNotExist();

        assertThatThrownBy(() -> EntityStore.delete(existingFile))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("read only");
        assertThat(Files.readString(existingFile)).isEqualTo(originalContent);
    }

    @Test
    void whenReadOnlyIsDisabled_thenWritesAndDeletesWork() {
        System.setProperty(READ_ONLY_PROPERTY, "false");
        Path file = filestoreRoot.resolve("writable.yaml");

        EntityStore.write(file, new FileRealmEntity());
        assertThat(file).isRegularFile();

        EntityStore.delete(file);
        assertThat(file).doesNotExist();
    }
}
