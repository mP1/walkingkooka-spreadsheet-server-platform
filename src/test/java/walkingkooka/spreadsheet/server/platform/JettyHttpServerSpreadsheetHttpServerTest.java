/*
 * Copyright 2019 Miroslav Pokorny (github.com/mP1)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package walkingkooka.spreadsheet.server.platform;

import org.junit.jupiter.api.Test;
import walkingkooka.Cast;
import walkingkooka.collect.list.Lists;
import walkingkooka.currency.CurrencyExchangeRaters;
import walkingkooka.environment.AuditInfo;
import walkingkooka.environment.ReadOnlyEnvironmentValueException;
import walkingkooka.net.AbsoluteUrl;
import walkingkooka.net.IpPort;
import walkingkooka.net.header.MediaType;
import walkingkooka.net.http.server.HttpHandler;
import walkingkooka.net.http.server.HttpHandlers;
import walkingkooka.props.Properties;
import walkingkooka.reflect.PublicClassTesting;
import walkingkooka.reflect.ThrowableTesting;
import walkingkooka.spreadsheet.SpreadsheetContext;
import walkingkooka.spreadsheet.convert.SpreadsheetConverterContexts;
import walkingkooka.spreadsheet.engine.SpreadsheetEngineContext;
import walkingkooka.spreadsheet.environment.SpreadsheetEnvironmentContextTesting;
import walkingkooka.spreadsheet.expression.SpreadsheetExpressionEvaluationContext;
import walkingkooka.spreadsheet.meta.SpreadsheetMetadata;
import walkingkooka.spreadsheet.meta.SpreadsheetMetadataPropertyName;
import walkingkooka.spreadsheet.reference.SpreadsheetExpressionReferenceLoaders;
import walkingkooka.spreadsheet.server.SpreadsheetServerContext;
import walkingkooka.storage.StorageContextTesting;
import walkingkooka.storage.StoragePath;
import walkingkooka.storage.StoragePathList;
import walkingkooka.storage.StorageValue;
import walkingkooka.storage.StorageValueInfo;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;

public final class JettyHttpServerSpreadsheetHttpServerTest implements PublicClassTesting<JettyHttpServerSpreadsheetHttpServer>,
    SpreadsheetEnvironmentContextTesting,
    StorageContextTesting,
    ThrowableTesting {

    private final static AbsoluteUrl SERVER_URL = AbsoluteUrl.parseAbsolute("https://localhost:4000");

    private final static HttpHandler<SpreadsheetServerContext> PUBLIC_HTTP_HANDLER = HttpHandlers.fake();

    private final static IpPort SSH_PORT = IpPort.with(2000);

    @Test
    public void testMainWithZeroArgs() {
        this.getMessageAndCheck(
            assertThrows(
                IllegalArgumentException.class,
                () -> JettyHttpServerSpreadsheetHttpServer.main(
                    new String[0]
                )
            ),
            "Missing charset, httpServerUrl, sshdPort, indentation, lineEnding, defaultLocale, loggingLevel, publicHttpHandler, defaultUser for jetty HttpServer"
        );
    }

    @Test
    public void testMainWithOneArgs() {
        this.getMessageAndCheck(
            assertThrows(
                IllegalArgumentException.class,
                () -> JettyHttpServerSpreadsheetHttpServer.main(
                    new String[]{
                        "11"
                    }
                )
            ),
            "Missing httpServerUrl, sshdPort, indentation, lineEnding, defaultLocale, loggingLevel, publicHttpHandler, defaultUser for jetty HttpServer"
        );
    }

    @Test
    public void testMainWithEightArgs() {
        this.getMessageAndCheck(
            assertThrows(
                IllegalArgumentException.class,
                () -> JettyHttpServerSpreadsheetHttpServer.main(
                    new String[]{
                        "11",
                        "22",
                        "33",
                        "44",
                        "55",
                        "66",
                        "77",
                        "88"
                    }
                )
            ),
            "Missing defaultUser for jetty HttpServer"
        );
    }

    @Test
    public void testSpreadsheetMetadataCreatorWithoutLocale() {
        final SpreadsheetServerContext spreadsheetServerContext = this.startServerAndSpreadsheetServerContext();

        final SpreadsheetMetadata metadata = spreadsheetServerContext.createMetadata(
            USER,
            Optional.empty()
        );

        metadata.spreadsheetConverterContext(
            SpreadsheetConverterContexts.NO_VALIDATION_REFERENCE,
            SpreadsheetMetadataPropertyName.FORMULA_CONVERTER,
            SPREADSHEET_LABEL_NAME_RESOLVER,
            MEDIA_TYPE_DETECTOR,
            MULTIPLIER,
            SPREADSHEET_METADATA_LOADER,
            CONVERTER_PROVIDER,
            CURRENCY_LOCALE_CONTEXT,
            SPREADSHEET_ENVIRONMENT_CONTEXT,
            PROVIDER_CONTEXT
        );
    }

    @Test
    public void testSpreadsheetMetadataCreatorWithDifferentLocale() {
        final SpreadsheetServerContext spreadsheetServerContext = this.startServerAndSpreadsheetServerContext();

        final SpreadsheetMetadata metadata = spreadsheetServerContext.createMetadata(
            USER,
            OPTIONAL_DIFFERENT_LOCALE
        );

        metadata.spreadsheetConverterContext(
            SpreadsheetConverterContexts.NO_VALIDATION_REFERENCE,
            SpreadsheetMetadataPropertyName.FORMULA_CONVERTER,
            SPREADSHEET_LABEL_NAME_RESOLVER,
            MEDIA_TYPE_DETECTOR,
            MULTIPLIER,
            SPREADSHEET_METADATA_LOADER,
            CONVERTER_PROVIDER,
            CURRENCY_LOCALE_CONTEXT,
            SPREADSHEET_ENVIRONMENT_CONTEXT,
            PROVIDER_CONTEXT
        );
    }

    @Test
    public void testStorageCurrentWorkingDirectory() {
        final SpreadsheetServerContext spreadsheetServerContext = this.startServerAndSpreadsheetServerContext();

        final SpreadsheetContext spreadsheetContext = spreadsheetServerContext.createEmptySpreadsheet(OPTIONAL_LOCALE);

        final SpreadsheetEngineContext engineContext = spreadsheetContext.spreadsheetEngineContext();

        final StorageValue storageValue = StorageValue.with(
            StoragePath.parse(
                "/value111.txt"
            )
        ).setValue(
            Optional.of("HelloWorld111")
        );

        this.saveStorageAndCheck(
            engineContext,
            storageValue,
            storageValue
        );

        this.loadStorageAndCheck(
            engineContext,
            storageValue.path(),
            storageValue
        );

        final StoragePath homeStoragePath = StoragePath.parse(
            StoragePath.CURRENT_WORKING_DIRECTORY_PREFIX + "/value111.txt"
        );

        final StorageValue homeStorageValue = storageValue.setPath(homeStoragePath);

        this.loadStorageAndCheck(
            engineContext,
            homeStoragePath,
            homeStorageValue
        );
    }

    @Test
    public void testStorageEnv() {
        final SpreadsheetServerContext spreadsheetServerContext = this.startServerAndSpreadsheetServerContext();

        final SpreadsheetContext spreadsheetContext = spreadsheetServerContext.createEmptySpreadsheet(OPTIONAL_LOCALE);

        final SpreadsheetEngineContext engineContext = spreadsheetContext.spreadsheetEngineContext();

        final StoragePath path = StoragePath.parse(
            StoragePath.ENV_PREFIX + "/locale"
        );

        this.loadStorageAndCheck(
            engineContext,
            path,
            StorageValue.with(path)
                .setValue(
                    Cast.to(OPTIONAL_LOCALE)
                )
        );
    }

    @Test
    public void testStorageHomeDirectory() {
        final SpreadsheetServerContext spreadsheetServerContext = this.startServerAndSpreadsheetServerContext();

        final SpreadsheetContext spreadsheetContext = spreadsheetServerContext.createEmptySpreadsheet(OPTIONAL_LOCALE);

        final SpreadsheetEngineContext engineContext = spreadsheetContext.spreadsheetEngineContext();

        final StorageValue storageValue = StorageValue.with(
            StoragePath.parse(
                StoragePath.USERS_DIRECTORY_PREFIX + "/" + DIFFERENT_USER.value() + "/value111.txt"
            )
        ).setValue(
            Optional.of("HelloWorld111")
        );

        this.saveStorageAndCheck(
            engineContext,
            storageValue,
            storageValue
        );

        this.loadStorageAndCheck(
            engineContext,
            storageValue.path(),
            storageValue
        );

        final StoragePath homeStoragePath = StoragePath.parse(
            StoragePath.HOME_DIRECTORY_PREFIX + "/value111.txt"
        );

        final StorageValue homeStorageValue = storageValue.setPath(homeStoragePath);

        this.loadStorageAndCheck(
            engineContext,
            homeStoragePath,
            homeStorageValue
        );
    }

    /**
     * <pre>
     * StoragePathList
     *  /
     *  /cwd
     *  /env
     *  /home
     *  /mount-point-paths
     *  /samples
     * </pre>
     */
    @Test
    public void testStorageMountPointPaths() {
        final SpreadsheetServerContext spreadsheetServerContext = this.startServerAndSpreadsheetServerContext();

        final SpreadsheetContext spreadsheetContext = spreadsheetServerContext.createEmptySpreadsheet(OPTIONAL_LOCALE);

        final SpreadsheetEngineContext engineContext = spreadsheetContext.spreadsheetEngineContext();

        this.loadStorageAndCheck(
            engineContext,
            StoragePath.MOUNT_POINT_PATHS,
            StorageValue.with(StoragePath.MOUNT_POINT_PATHS)
                .setValue(
                    Optional.of(
                        StoragePathList.EMPTY.setElements(
                            Lists.of(
                                StoragePath.ROOT,
                                StoragePath.CURRENT_WORKING_DIRECTORY_PREFIX,
                                StoragePath.ENV_PREFIX,
                                StoragePath.HOME_DIRECTORY_PREFIX,
                                StoragePath.MOUNT_POINT_PATHS,
                                StoragePath.parse("/samples")
                            )
                        )
                    )
                )
        );
    }

    @Test
    public void testStorageSamples() {
        final SpreadsheetServerContext spreadsheetServerContext = this.startServerAndSpreadsheetServerContext();

        final SpreadsheetContext spreadsheetContext = spreadsheetServerContext.createEmptySpreadsheet(OPTIONAL_LOCALE);

        final SpreadsheetEngineContext engineContext = spreadsheetContext.spreadsheetEngineContext();

        final StoragePath storagePath = StoragePath.parse("/samples/CurrencyExchangeRates.properties");

        final Properties properties = Properties.parse(
            "AUD-NZD=0.9\n" +
                "AUD-USD=1.5\n" +
                "NZD-AUD=1.1\n" +
                "USD-AUD=0.7\n"
        );

        CurrencyExchangeRaters.properties(
            properties,
            Double::parseDouble
        );

        this.loadStorageAndCheck(
            engineContext,
            storagePath,
            StorageValue.with(storagePath)
                .setValue(
                    Optional.of(properties)
                ).setContentType(
                    Optional.of(MediaType.TEXT_PROPERTIES)
                )
        );
    }

    @Test
    public void testStorageListSpreadsheets() {
        final SpreadsheetServerContext spreadsheetServerContext = this.startServerAndSpreadsheetServerContext();

        final SpreadsheetContext spreadsheetContext = spreadsheetServerContext.createEmptySpreadsheet(OPTIONAL_LOCALE);

        spreadsheetContext.setCurrentWorkingDirectory(OPTIONAL_CURRENT_WORKING_DIRECTORY);
        spreadsheetContext.setHomeDirectory(OPTIONAL_HOME_DIRECTORY);

        final SpreadsheetEngineContext engineContext = spreadsheetContext.spreadsheetEngineContext();

        this.listStorageAndCheck(
            engineContext,
            StoragePath.parse("/spreadsheet"),
            0,
            2,
            StorageValueInfo.with(
                StoragePath.parse("/spreadsheet/1"),
                AuditInfo.create(
                    DIFFERENT_USER,
                    NOW
                )
            )
        );
    }

    @Test
    public void testStorageListCellsFails() {
        final SpreadsheetServerContext spreadsheetServerContext = this.startServerAndSpreadsheetServerContext();
        final SpreadsheetContext spreadsheetContext = spreadsheetServerContext.createEmptySpreadsheet(OPTIONAL_LOCALE);

        final SpreadsheetEngineContext engineContext = spreadsheetContext.spreadsheetEngineContext();

        assertThrows(
            ReadOnlyEnvironmentValueException.class,
            () -> this.checkEquals(
                Lists.of(
                    StorageValueInfo.with(
                        StoragePath.parse("/spreadsheet/1/cell/"),
                        AuditInfo.create(
                            DIFFERENT_USER,
                            NOW
                        )
                    )
                ),
                engineContext.spreadsheetExpressionEvaluationContext(
                    SpreadsheetExpressionEvaluationContext.NO_SPREADSHEET_CELL,
                    SpreadsheetExpressionReferenceLoaders.empty()
                ).listStorage(
                    StoragePath.parse("/spreadsheet/1/cell"),
                    0,
                    2
                )
            )
        );
    }

    @Test
    public void testStartStop() {
        final JettyHttpServerSpreadsheetHttpServer server = this.createHettyHttpServerSpreadsheetHttpServer();
        try {
            server.start();
        } finally {
            server.stop();
        }
    }

    private JettyHttpServerSpreadsheetHttpServer createHettyHttpServerSpreadsheetHttpServer() {
        return JettyHttpServerSpreadsheetHttpServer.with(
            CHARSET,
            SERVER_URL,
            SSH_PORT,
            CURRENCY,
            INDENTATION,
            LINE_ENDING,
            LOCALE,
            LOGGING_LEVEL,
            PUBLIC_HTTP_HANDLER,
            OPTIONAL_USER,
            HAS_NOW
        );
    }

    private SpreadsheetServerContext startServerAndSpreadsheetServerContext() {
        return this.createHettyHttpServerSpreadsheetHttpServer()
            .getOrCreateSpreadsheetServerContext(
                OPTIONAL_DIFFERENT_USER,
                OPTIONAL_DIFFERENT_LOCALE
            );
    }

    // Class............................................................................................................

    @Override
    public Class<JettyHttpServerSpreadsheetHttpServer> type() {
        return JettyHttpServerSpreadsheetHttpServer.class;
    }
}
