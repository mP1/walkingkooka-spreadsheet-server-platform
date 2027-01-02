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

import javaemul.internal.annotations.GwtIncompatible;
import walkingkooka.Binary;
import walkingkooka.Cast;
import walkingkooka.StartableStoppable;
import walkingkooka.collect.map.Maps;
import walkingkooka.convert.BinaryNumberConverterFunction;
import walkingkooka.convert.Converters;
import walkingkooka.currency.CurrencyCode;
import walkingkooka.currency.CurrencyContext;
import walkingkooka.currency.CurrencyContexts;
import walkingkooka.currency.CurrencyExchange;
import walkingkooka.currency.CurrencyExchangeRater;
import walkingkooka.currency.CurrencyExchangeRaterContext;
import walkingkooka.currency.CurrencyLocaleContext;
import walkingkooka.datetime.HasNow;
import walkingkooka.environment.AuditInfo;
import walkingkooka.environment.CanParseEnvironmentValueName;
import walkingkooka.environment.EnvironmentContext;
import walkingkooka.environment.EnvironmentContexts;
import walkingkooka.environment.EnvironmentValueName;
import walkingkooka.locale.LocaleContext;
import walkingkooka.locale.LocaleContexts;
import walkingkooka.logging.CanLogs;
import walkingkooka.logging.LoggerPath;
import walkingkooka.logging.LoggingContext;
import walkingkooka.logging.LoggingLevel;
import walkingkooka.net.AbsoluteUrl;
import walkingkooka.net.IpPort;
import walkingkooka.net.Url;
import walkingkooka.net.UrlPath;
import walkingkooka.net.UrlScheme;
import walkingkooka.net.email.EmailAddress;
import walkingkooka.net.header.ETagComputers;
import walkingkooka.net.header.MediaTypeDetector;
import walkingkooka.net.header.apache.tika.ApacheTikaMediaTypeDetectors;
import walkingkooka.net.http.server.HttpHandler;
import walkingkooka.net.http.server.HttpHandlers;
import walkingkooka.net.http.server.HttpServer;
import walkingkooka.net.http.server.WebFile;
import walkingkooka.net.http.server.hateos.HateosHandlerContext;
import walkingkooka.net.http.server.hateos.HateosHandlerContexts;
import walkingkooka.net.http.server.jetty.JettyHttpServer;
import walkingkooka.plugin.JarFileTesting;
import walkingkooka.plugin.PluginArchiveManifest;
import walkingkooka.plugin.ProviderContext;
import walkingkooka.predicate.Predicates;
import walkingkooka.spreadsheet.compare.provider.SpreadsheetComparatorProviders;
import walkingkooka.spreadsheet.convert.SpreadsheetConverterContext;
import walkingkooka.spreadsheet.convert.provider.SpreadsheetConvertersConverterProviders;
import walkingkooka.spreadsheet.currency.provider.SpreadsheetCurrencyExchangeRaterProviders;
import walkingkooka.spreadsheet.engine.SpreadsheetEngine;
import walkingkooka.spreadsheet.engine.SpreadsheetEngineContext;
import walkingkooka.spreadsheet.engine.SpreadsheetEngineContexts;
import walkingkooka.spreadsheet.engine.SpreadsheetEngines;
import walkingkooka.spreadsheet.environment.SpreadsheetEnvironmentContext;
import walkingkooka.spreadsheet.environment.SpreadsheetEnvironmentContextFactory;
import walkingkooka.spreadsheet.environment.SpreadsheetEnvironmentContexts;
import walkingkooka.spreadsheet.export.provider.SpreadsheetExporterProviders;
import walkingkooka.spreadsheet.expression.SpreadsheetExpressionFunctions;
import walkingkooka.spreadsheet.expression.function.provider.SpreadsheetExpressionFunctionProviders;
import walkingkooka.spreadsheet.format.pattern.SpreadsheetPattern;
import walkingkooka.spreadsheet.format.provider.SpreadsheetFormatterProvider;
import walkingkooka.spreadsheet.format.provider.SpreadsheetFormatterProviders;
import walkingkooka.spreadsheet.format.provider.SpreadsheetFormatterSelector;
import walkingkooka.spreadsheet.importer.provider.SpreadsheetImporterProviders;
import walkingkooka.spreadsheet.meta.HasSpreadsheetMetadataTesting;
import walkingkooka.spreadsheet.meta.SpreadsheetId;
import walkingkooka.spreadsheet.meta.SpreadsheetMetadata;
import walkingkooka.spreadsheet.meta.SpreadsheetMetadataContext;
import walkingkooka.spreadsheet.meta.SpreadsheetMetadataContexts;
import walkingkooka.spreadsheet.meta.SpreadsheetMetadataCreator;
import walkingkooka.spreadsheet.meta.SpreadsheetMetadataMissingComponents;
import walkingkooka.spreadsheet.meta.SpreadsheetMetadataPropertyName;
import walkingkooka.spreadsheet.meta.SpreadsheetName;
import walkingkooka.spreadsheet.meta.store.SpreadsheetMetadataStore;
import walkingkooka.spreadsheet.meta.store.SpreadsheetMetadataStores;
import walkingkooka.spreadsheet.parser.provider.SpreadsheetParserProvider;
import walkingkooka.spreadsheet.parser.provider.SpreadsheetParserProviders;
import walkingkooka.spreadsheet.parser.provider.SpreadsheetParserSelector;
import walkingkooka.spreadsheet.provider.SpreadsheetProvider;
import walkingkooka.spreadsheet.provider.SpreadsheetProviderContexts;
import walkingkooka.spreadsheet.provider.SpreadsheetProviders;
import walkingkooka.spreadsheet.reference.SpreadsheetSelection;
import walkingkooka.spreadsheet.server.SpreadsheetHttpServer;
import walkingkooka.spreadsheet.server.SpreadsheetServerContext;
import walkingkooka.spreadsheet.server.SpreadsheetServerContexts;
import walkingkooka.spreadsheet.storage.SpreadsheetStorageContext;
import walkingkooka.spreadsheet.storage.SpreadsheetStorageContexts;
import walkingkooka.spreadsheet.storage.SpreadsheetStorages;
import walkingkooka.spreadsheet.store.repo.SpreadsheetStoreRepositories;
import walkingkooka.spreadsheet.store.repo.SpreadsheetStoreRepository;
import walkingkooka.storage.Storage;
import walkingkooka.storage.StorageEnvironmentContexts;
import walkingkooka.storage.StorageMountPoint;
import walkingkooka.storage.StorageName;
import walkingkooka.storage.StoragePath;
import walkingkooka.terminal.TerminalContext;
import walkingkooka.terminal.TerminalContexts;
import walkingkooka.terminal.TerminalId;
import walkingkooka.terminal.apachesshd.ApacheSshdServer;
import walkingkooka.terminal.server.TerminalServerContext;
import walkingkooka.terminal.server.TerminalServerContexts;
import walkingkooka.text.CharSequences;
import walkingkooka.text.Indentation;
import walkingkooka.text.LineEnding;
import walkingkooka.text.TextPrinting;
import walkingkooka.text.printer.IndentingPrinters;
import walkingkooka.text.printer.Printers;
import walkingkooka.tree.expression.ExpressionNumberKind;
import walkingkooka.tree.expression.convert.ExpressionNumberBinaryNumberConverterFunctions;
import walkingkooka.tree.json.marshall.JsonNodeMarshallContexts;
import walkingkooka.tree.json.marshall.JsonNodeMarshallUnmarshallContext;
import walkingkooka.tree.json.marshall.JsonNodeMarshallUnmarshallContexts;
import walkingkooka.tree.json.marshall.JsonNodeUnmarshallContexts;
import walkingkooka.validation.form.provider.FormHandlerProviders;
import walkingkooka.validation.provider.ValidatorProviders;

import java.io.IOException;
import java.math.MathContext;
import java.math.RoundingMode;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Currency;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Creates a {@link SpreadsheetHttpServer} with memory stores using a Jetty server using the scheme/host/port from cmd line arguments.
 */
public final class JettyHttpServerSpreadsheetHttpServer extends JettyHttpServerSpreadsheetHttpServerGwt
    implements StartableStoppable,
    JarFileTesting {

    LoggerPath SERVER_LOGGER = LoggerPath.parse("server");

    private final static MediaTypeDetector MEDIA_TYPE_DETECTOR = ApacheTikaMediaTypeDetectors.apacheTika();

    private final static BinaryNumberConverterFunction<SpreadsheetConverterContext> MULTIPLIER = ExpressionNumberBinaryNumberConverterFunctions.multiply();

    private final static SpreadsheetEngine SPREADSHEET_ENGINE = SpreadsheetEngines.logging(
        SpreadsheetEngines.basic()
    );

    /**
     * Starts a server on the scheme/host/port passed as arguments, serving files from the current directory.
     */
    public static void main(final String[] args) throws Exception {
        switch (args.length) {
            case 0:
                throw new IllegalArgumentException("Missing charset, httpServerUrl, sshdPort, indentation, lineEnding, defaultLocale, loggingLevel, publicHttpHandler, defaultUser for jetty HttpServer");
            case 1:
                throw new IllegalArgumentException("Missing httpServerUrl, sshdPort, indentation, lineEnding, defaultLocale, loggingLevel, publicHttpHandler, defaultUser for jetty HttpServer");
            case 2:
                throw new IllegalArgumentException("Missing sshdPort, currency, indentation, lineEnding, defaultLocale, loggingLevel, publicHttpHandler, defaultUser for jetty HttpServer");
            case 3:
                throw new IllegalArgumentException("Missing currency, lineEnding, defaultLocale, loggingLevel, publicHttpHandler, defaultUser for jetty HttpServer");
            case 4:
                throw new IllegalArgumentException("Missing indentation, lineEnding, defaultLocale, loggingLevel, publicHttpHandler, defaultUser for jetty HttpServer");
            case 5:
                throw new IllegalArgumentException("Missing lineEnding, defaultLocale, loggingLevel, publicHttpHandler, defaultUser for jetty HttpServer");
            case 6:
                throw new IllegalArgumentException("Missing default Locale, loggingLevel, publicHttpHandler, defaultUser for jetty HttpServer");
            case 7:
                throw new IllegalArgumentException("Missing default Locale, publicHttpHandler, defaultUser for jetty HttpServer");
            case 8:
                throw new IllegalArgumentException("Missing publicHttpHandler, defaultUser for jetty HttpServer");
            case 9:
                throw new IllegalArgumentException("Missing defaultUser for jetty HttpServer");
            default:
                with(
                    charset(args[0]),
                    httpServerUrl(args[1]),
                    sshdPort(args[2]),
                    currency(args[3]),
                    indentation(args[4]),
                    lineEnding(args[5]),
                    locale(args[6]),
                    loggingLevel(args[7]),
                    publicServer(args[8]),
                    user(args[9]),
                    LocalDateTime::now
                ).start();
                break;
        }
    }

    private static Charset charset(final String string) {
        try {
            return Charset.forName(string);
        } catch (final IllegalArgumentException cause) {
            System.err.println("Invalid charset: " + cause.getMessage());
            throw cause;
        }
    }

    private static AbsoluteUrl httpServerUrl(final String string) {
        try {
            return Url.parseAbsolute(string);
        } catch (final IllegalArgumentException cause) {
            System.err.println("Invalid httpServerUrl: " + cause.getMessage());
            throw cause;
        }
    }

    private static IpPort sshdPort(final String string) {
        try {
            return IpPort.with(
                Integer.parseInt(string)
            );
        } catch (final IllegalArgumentException cause) {
            System.err.println("Invalid sshdPort: " + cause.getMessage());
            throw cause;
        }
    }

    private static Currency currency(final String string) {
        final Currency currency;
        try {
            currency = Currency.getInstance(string);
        } catch (final RuntimeException cause) {
            System.err.println("Invalid Currency (currencyCode): " + cause.getMessage());
            throw cause;
        }
        return currency;
    }
    
    private static Indentation indentation(final String string) {
        final Indentation indentation;
        try {
            indentation = Indentation.with(string);
        } catch (final RuntimeException cause) {
            System.err.println("Invalid Indentation: " + cause.getMessage());
            throw cause;
        }
        return indentation;
    }
    
    private static LineEnding lineEnding(final String string) {
        final LineEnding lineEnding;
        try {
            lineEnding = LineEnding.parse(string);
        } catch (final RuntimeException cause) {
            System.err.println("Invalid LineEnding: " + cause.getMessage());
            throw cause;
        }
        return lineEnding;
    }

    private static Locale locale(final String string) {
        final Locale defaultLocale;
        try {
            defaultLocale = Locale.forLanguageTag(string);
        } catch (final RuntimeException cause) {
            System.err.println("Invalid default Locale: " + cause.getMessage());
            throw cause;
        }
        return defaultLocale;
    }

    private static LoggingLevel loggingLevel(final String string) {
        final LoggingLevel loggingLevel;
        try {
            loggingLevel = LoggingLevel.valueOf(string);
        } catch (final RuntimeException cause) {
            System.err.println("Invalid LoggingLevel: " + cause.getMessage());
            throw cause;
        }
        return loggingLevel;
    }

    final static String DEV_MODE = "devMode";

    /**
     * A factory that takes a string with uris (currently only a file and jar) creating a function that
     * returns a {@link WebFile} for a {@link UrlPath}.
     */
    private static HttpHandler<SpreadsheetServerContext> publicServer(final String string) {
        final HttpHandler<SpreadsheetServerContext> httpServer;

        switch(string) {
            case DEV_MODE:
                httpServer = DominoKitDevModeHttpHandler.INSTANCE;
                break;
            default:
                final String message = "Invalid public server: " + CharSequences.quoteAndEscape(string);
                System.err.println(message);
                throw new IllegalArgumentException(message);
        }

        return httpServer;
    }

    private static Optional<EmailAddress> user(final String string) {
        final EmailAddress emailAddress;

        try {
            emailAddress = EmailAddress.parse(string);
        } catch (final RuntimeException cause) {
            System.err.println("Invalid user: " + cause.getMessage());
            throw cause;
        }
        return Optional.ofNullable(emailAddress);
    }

    public static JettyHttpServerSpreadsheetHttpServer with(final Charset charset,
                                                            final AbsoluteUrl httpServerUrl,
                                                            final IpPort sshdPort,
                                                            final Currency currency,
                                                            final Indentation indentation,
                                                            final LineEnding lineEnding,
                                                            final Locale defaultLocale,
                                                            final LoggingLevel loggingLevel,
                                                            final HttpHandler<SpreadsheetServerContext> publicServer,
                                                            final Optional<EmailAddress> defaultUser,
                                                            final HasNow hasNow) {
        return new JettyHttpServerSpreadsheetHttpServer(
            charset,
            httpServerUrl,
            sshdPort,
            currency,
            indentation,
            lineEnding,
            defaultLocale,
            loggingLevel,
            publicServer,
            defaultUser,
            hasNow
        );
    }

    private JettyHttpServerSpreadsheetHttpServer(final Charset charset,
                                                 final AbsoluteUrl httpServerUrl,
                                                 final IpPort sshdPort,
                                                 final Currency currency,
                                                 final Indentation indentation,
                                                 final LineEnding lineEnding,
                                                 final Locale defaultLocale,
                                                 final LoggingLevel loggingLevel,
                                                 final HttpHandler<SpreadsheetServerContext> publicServer,
                                                 final Optional<EmailAddress> defaultUser,
                                                 final HasNow hasNow) {
        super();

        this.charset = charset;
        this.httpServerUrl = httpServerUrl;
        this.sshdPort = sshdPort;
        this.currency = currency;
        this.indentation = indentation;
        this.lineEnding = lineEnding;
        this.defaultLocale = defaultLocale;
        this.loggingLevel = loggingLevel;
        this.publicServer = publicServer;
        this.defaultUser = defaultUser;
        this.hasNow = hasNow;

        this.localeContext = localeContext(this.defaultLocale);

        this.currencyContext = CurrencyContexts.readOnly(
            CurrencyContexts.jre(
                Currency.getInstance(this.defaultLocale),
                new CurrencyExchangeRater<>() {
                    @Override
                    public Set<CurrencyExchange> currencyExchanges(final CurrencyExchangeRaterContext context) {
                        return Set.of(
                            CurrencyExchange.with(
                                CurrencyCode.parse("AUD"),
                                CurrencyCode.parse("NZD")
                            )
                        );
                    }

                    @Override
                    public Optional<Number> currencyExchangeRate(final CurrencyExchange currencyExchange,
                                                                 final Optional<LocalDateTime> dateTime,
                                                                 final CurrencyExchangeRaterContext context) {
                        return Optional.of(
                            1.0f *
                                Currency.getInstance(
                                        currencyExchange.from()
                                            .value()
                                    ).getDisplayName()
                                    .length() /
                                Currency.getInstance(
                                        currencyExchange.to()
                                            .value()
                                    ).getDisplayName()
                                    .length()
                        );
                    }

                    @Override
                    public Set<CurrencyExchange> findCurrencyExchangeByText(final String text,
                                                                            final int offset,
                                                                            final int count, CurrencyExchangeRaterContext context) {
                        return Set.of();
                    }
                },
                this.localeContext
            )
        );

        this.currencyLocaleContext = this.currencyContext.setLocaleContext(this.localeContext);

        this.metadataStore = SpreadsheetMetadataStores.spreadsheetCellStoreAction(
            SpreadsheetMetadataStores.treeMap(),
            (id) -> this.getOrCreateSpreadsheetStoreRepository(id)
                .orElseThrow(id::missingSpreadsheetException)
                .cells()
        );

        this.spreadsheetMetadataCreator = this::spreadsheetMetadataCreator;

        this.spreadsheetMetadataContext = this.spreadsheetMetadataContext();

        this.spreadsheetProvider = this.spreadsheetProvider();

        this.terminalServerContext = TerminalServerContexts.basic(this::nextTerminalId);
    }

    /**
     * Creates but does not start the {@link ApacheSshdServer} instance.
     */
    private ApacheSshdServer apacheSshdServer() {
        return ApacheSshdServer.with(
            this.sshdPort,
            (u, p) -> p.length() > 0, // TODO password authenticator https://github.com/mP1/walkingkooka-spreadsheet-server-platform/issues/355
            (u, pubKey) -> false, // TODO public key authentication not currently supported https://github.com/mP1/walkingkooka-spreadsheet-server-platform/issues/356
            this.localeContext, // CanLocaleForLanguageTag
            this::terminalContext,
            this.terminalSpreadsheetEnvironmentContext(),
            this.terminalServerContext
        );
    }

    private final IpPort sshdPort;

    private final TerminalServerContext terminalServerContext;

    /**
     * Creates the {@link SpreadsheetServerContext} for the given user. Note this instance will be shared by the
     * {@link EmailAddress user} across all spreadsheet instances.
     */
    private SpreadsheetServerContext createSpreadsheetServerContext(final Optional<EmailAddress> user,
                                                                    final Optional<Locale> locale) {
        final SpreadsheetEnvironmentContext spreadsheetEnvironmentContext = this.spreadsheetEnvironmentContext(user);

        if(locale.isPresent()) {
            EnvironmentValueName.LOCALE.setEnvironmentValue(
                locale.get(),
                spreadsheetEnvironmentContext
            );
        }

        return SpreadsheetServerContexts.basic(
            MEDIA_TYPE_DETECTOR,
            MULTIPLIER,
            SPREADSHEET_ENGINE,
            this::getOrCreateSpreadsheetStoreRepository,
            this.spreadsheetProvider,
            this.currencyLocaleContext,
            spreadsheetEnvironmentContext,
            this.spreadsheetMetadataContext,
            this.hateosHandlerContext(
                spreadsheetEnvironmentContext, // CanParseEnvironmentValueName
                spreadsheetEnvironmentContext // LoggingContext
            ),
            this.providerContext(
                user,
                locale
            ),
            TerminalServerContexts.userFiltered(
                user::equals, // only show current user TerminalContext.
                this.terminalServerContext
            )
        );
    }

    /**
     * Fetches or lazily creates a {@link Storage} for the given user, so each has their own individual and separate..
     */
    private Storage<SpreadsheetStorageContext> storage(final Optional<EmailAddress> user) {
        Storage<SpreadsheetStorageContext> storage = this.userToStorage.get(user);

        if (null == storage) {
            final SpreadsheetStorageContext context = SpreadsheetStorageContexts.fake();

            storage = SpreadsheetStorages.mount(
                SpreadsheetStorages.router(
                    SpreadsheetStorages.cell(),
                    SpreadsheetStorages.form(),
                    SpreadsheetStorages.label(),
                    SpreadsheetStorages.metadata(),
                    SpreadsheetStorages.treeMapStore()
                )
            );

            storage.mount(
                StorageMountPoint.with(
                    StoragePath.CURRENT_WORKING_DIRECTORY_PREFIX,
                    SpreadsheetStorages.currentWorkingDirectory()
                ),
                context
            );

            storage.mount(
                StorageMountPoint.with(
                    StoragePath.HOME_DIRECTORY_PREFIX,
                    SpreadsheetStorages.homeDirectory()
                ),
                context
            );

            storage.mount(
                StorageMountPoint.with(
                    StoragePath.ENV_PREFIX,
                    SpreadsheetStorages.env()
                ),
                context
            );

            storage.mount(
                StorageMountPoint.with(
                    StoragePath.MOUNT_POINT_PATHS,
                    SpreadsheetStorages.mountPointPaths()
                ),
                context
            );

            mountSamples(
                storage,
                context
            );

            this.userToStorage.put(
                user,
                storage
            );
        }

        return storage;
    }

    @GwtIncompatible
    static void mountSamples(final Storage<SpreadsheetStorageContext> storage,
                             final SpreadsheetStorageContext context) {
        try {
            storage.mount(
                StorageMountPoint.with(
                    StoragePath.parse("/samples"),
                    SpreadsheetStorages.nativeFile(
                        Path.of(
                            Path.of("./src/main/resources/samples")
                                .toFile()
                                .getCanonicalPath()
                        ),
                        context
                    )
                ),
                context
            );
        } catch (final IOException rethrow) {
            throw new IllegalArgumentException(rethrow);
        }
    }

    /**
     * Each user is given a separate {@link Storage}.
     */
    private final Map<Optional<EmailAddress>, Storage<SpreadsheetStorageContext>> userToStorage = new ConcurrentHashMap<>();

    /**
     * Starts a new shell session.
     */
    private Object evaluateTerminalExpression(final String expression,
                                              final TerminalContext terminalContext) {
        final Optional<EmailAddress> user = terminalContext.user();
        final Optional<Locale> locale = EnvironmentValueName.LOCALE.getEnvironmentValue(terminalContext);

        final SpreadsheetMetadataContext spreadsheetMetadataContext = this.spreadsheetMetadataContext;

        final SpreadsheetServerContext spreadsheetServerContext = this.getOrCreateSpreadsheetServerContext(
            user,
            locale
        );

        final SpreadsheetEngineContext engineContext = SpreadsheetEngineContexts.spreadsheetEnvironmentContext(
            MEDIA_TYPE_DETECTOR,
            MULTIPLIER,
            SPREADSHEET_ENGINE,
            spreadsheetServerContext, // SpreadsheetContextSupplier
            this.currencyLocaleContext,
            SpreadsheetEnvironmentContexts.basic(
                spreadsheetMetadataContext, // SpreadsheetMetadataLoader
                this.storage(user),
                StorageEnvironmentContexts.basic(terminalContext)
            ),
            spreadsheetMetadataContext,
            terminalContext,
            this.spreadsheetProvider,
            this.providerContext(
                user,
                locale
            )
        );

        return SPREADSHEET_ENGINE.evaluate(
            expression,
            engineContext
        );
    }

    /**
     * Gets an existing or create a {@link SpreadsheetServerContext} for the given {@link EmailAddress}.
     */
    // @VisibleForTesting
    SpreadsheetServerContext getOrCreateSpreadsheetServerContext(final Optional<EmailAddress> user,
                                                                 final Optional<Locale> createContextLocale) {
        SpreadsheetServerContext spreadsheetServerContext = this.userEmailAddressToSpreadsheetServerContext.get(user);
        if (null == spreadsheetServerContext) {
            spreadsheetServerContext = this.createSpreadsheetServerContext(
                user,
                createContextLocale
            );

            this.userEmailAddressToSpreadsheetServerContext.put(
                user,
                spreadsheetServerContext
            );
        }
        return spreadsheetServerContext;
    }

    private final Map<Optional<EmailAddress>, SpreadsheetServerContext> userEmailAddressToSpreadsheetServerContext = Maps.concurrent();

    /**
     * Lazily creates or returns a shared {@link SpreadsheetStoreRepository} for the given {@link SpreadsheetId}.
     * Instances may be shared across different users.
     */
    private Optional<SpreadsheetStoreRepository> getOrCreateSpreadsheetStoreRepository(final SpreadsheetId spreadsheetId) {
        SpreadsheetStoreRepository repo = this.spreadsheetIdToStoreRepository.get(spreadsheetId);
        if (null == repo) {
            repo = SpreadsheetStoreRepositories.treeMap(this.metadataStore);

            this.spreadsheetIdToStoreRepository.put(
                spreadsheetId,
                repo
            );
        }

        return Optional.of(repo);
    }

    /**
     * The global shared {@link SpreadsheetMetadataStore}.
     */
    private final SpreadsheetMetadataStore metadataStore;

    private final Map<SpreadsheetId, SpreadsheetStoreRepository> spreadsheetIdToStoreRepository = Maps.concurrent();

    private HateosHandlerContext hateosHandlerContext(final CanParseEnvironmentValueName canParseEnvironmentValueName,
                                                      final LoggingContext loggingContext) {
        return HateosHandlerContexts.basic(
            TextPrinting.with(
                this.indentation,
                this.lineEnding
            ).setCharset(this.charset),
            ETagComputers.md5(),
            this.jsonNodeMarshallUnmarshallContext(canParseEnvironmentValueName),
            loggingContext
        );
    }

    /**
     * Creates the {@link SpreadsheetHttpServer} which will serve all web requests.
     */
    private SpreadsheetHttpServer httpServer() {
        return SpreadsheetHttpServer.with(
            this.publicServer,
            this::jettyHttpServer,
            this::getOrCreateSpreadsheetServerContext,
            (r) -> this.defaultUser // hard-coded web user because authentication is not yet implemented
        );
    }

    private final HttpHandler<SpreadsheetServerContext> publicServer;

    /**
     * Creates a {@link JettyHttpServer} given the given host and port.
     */
    @GwtIncompatible
    private HttpServer jettyHttpServer(final HttpHandler<SpreadsheetServerContext> httpHandler) {
        final AbsoluteUrl serverUrl = this.httpServerUrl;

        return JettyHttpServer.with(
            serverUrl.host(),
            serverUrl.port()
                .orElse(
                    serverUrl.scheme()
                        .equals(UrlScheme.HTTP) ?
                        IpPort.HTTP :
                        IpPort.HTTPS
                ),
            HttpHandlers.logging(httpHandler),
            this.createSpreadsheetServerContext(
                this.defaultUser,
                Optional.of(this.defaultLocale)
            )
        );
    }

    private final AbsoluteUrl httpServerUrl;

    private JsonNodeMarshallUnmarshallContext jsonNodeMarshallUnmarshallContext(final CanParseEnvironmentValueName canParseEnvironmentValueName) {
        return JsonNodeMarshallUnmarshallContexts.basic(
            JsonNodeMarshallContexts.basic(),
            JsonNodeUnmarshallContexts.basic(
                ExpressionNumberKind.DEFAULT,
                canParseEnvironmentValueName,
                this.currencyLocaleContext,
                MathContext.DECIMAL32
            )
        );
    }

    private static LocaleContext localeContext(final Locale locale) {
        return LocaleContexts.readOnly(
            LocaleContexts.jre(locale)
        );
    }

    /**
     * Prepares and merges the default and user locale, loading defaults and more.
     */
    // @VisibleForTesting
    SpreadsheetMetadata spreadsheetMetadataCreator(final EmailAddress creator,
                                                   final Optional<Locale> locale) {
        final Locale selectedLocale = locale.orElse(this.defaultLocale);

        return SpreadsheetMetadata.EMPTY
            .set(
                SpreadsheetMetadataPropertyName.SPREADSHEET_NAME,
                SpreadsheetName.with("Untitled")
            ).set(
                SpreadsheetMetadataPropertyName.LOCALE,
                selectedLocale
            ).set(
                SpreadsheetMetadataPropertyName.AUDIT_INFO,
                AuditInfo.create(
                    creator,
                    this.hasNow.now()
                )
            ).set(
                SpreadsheetMetadataPropertyName.VIEWPORT_HOME,
                SpreadsheetSelection.A1
            ).setDefaults(
                SpreadsheetMetadata.NON_LOCALE_DEFAULTS
                    .set(
                        SpreadsheetMetadataPropertyName.LOCALE,
                        selectedLocale
                    ).loadFromLocale(
                        this.currencyContext.setLocaleContext(
                            localeContext(selectedLocale)
                        )
                    ).set(
                        SpreadsheetMetadataPropertyName.CELL_CHARACTER_WIDTH,
                        1
                    ).set(
                        SpreadsheetMetadataPropertyName.DATE_OFFSET,
                        Converters.EXCEL_1900_DATE_SYSTEM_OFFSET
                    ).set(
                        SpreadsheetMetadataPropertyName.DEFAULT_YEAR,
                        1900
                    ).set(
                        SpreadsheetMetadataPropertyName.ERROR_FORMATTER,
                        SpreadsheetFormatterSelector.parse("badge-error default-text")
                    ).set(
                        SpreadsheetMetadataPropertyName.EXPRESSION_NUMBER_KIND,
                        ExpressionNumberKind.DOUBLE
                    ).set(
                        SpreadsheetMetadataPropertyName.FORMULA_FUNCTIONS,
                        SpreadsheetExpressionFunctionProviders.FORMULA
                    ).set(
                        SpreadsheetMetadataPropertyName.FORMATTING_FUNCTIONS,
                        SpreadsheetExpressionFunctionProviders.FORMATTING
                    ).set(
                        SpreadsheetMetadataPropertyName.FUNCTIONS,
                        SpreadsheetExpressionFunctionProviders.expressionFunctionProvider(SpreadsheetExpressionFunctions.NAME_CASE_SENSITIVITY)
                            .expressionFunctionInfos()
                            .aliasSet()
                    ).set(
                        SpreadsheetMetadataPropertyName.PRECISION,
                        MathContext.DECIMAL32.getPrecision()
                    ).set(
                        SpreadsheetMetadataPropertyName.QUERY_FUNCTIONS,
                        SpreadsheetExpressionFunctionProviders.FIND
                    ).set(
                        SpreadsheetMetadataPropertyName.ROUNDING_MODE,
                        RoundingMode.HALF_UP
                    ).set(
                        SpreadsheetMetadataPropertyName.TEXT_FORMATTER,
                        SpreadsheetPattern.DEFAULT_TEXT_FORMAT_PATTERN.spreadsheetFormatterSelector()
                    ).set(
                        SpreadsheetMetadataPropertyName.TWO_DIGIT_YEAR,
                        20
                    ).set(
                        SpreadsheetMetadataPropertyName.VALIDATION_FUNCTIONS,
                        SpreadsheetExpressionFunctionProviders.VALIDATION
                    )
            );
    }

    private SpreadsheetMetadataContext spreadsheetMetadataContext() {
        return SpreadsheetMetadataContexts.basic(
            this.spreadsheetMetadataCreator,
            this.metadataStore
        );
    }

    private final SpreadsheetMetadataCreator spreadsheetMetadataCreator;

    private final SpreadsheetMetadataContext spreadsheetMetadataContext;

    /**
     * Allocates globally unique {@link TerminalId} for any created {@link TerminalContext}.
     */
    private TerminalId nextTerminalId() {
        return TerminalId.with(
            this.nextTerminalId.incrementAndGet()
        );
    }

    private final AtomicLong nextTerminalId = new AtomicLong();

    /**
     * Creates a {@link ProviderContext} with the given {@link EmailAddress user} and {@link Locale}, all other
     * state is common for all users
     */
    private ProviderContext providerContext(final Optional<EmailAddress> user,
                                            final Optional<Locale> locale) {
        final Map<String, byte[]> fileToContent = Maps.sorted();
        fileToContent.put(
            "dir111/file111.txt",
            "Hello".getBytes(this.charset)
        );
        fileToContent.put(
            "file-2.bin",
            new byte[0]
        );
        for (int i = 3; i < 100; i++) {
            fileToContent.put(
                "file" + i + ".txt",
                "Hello".getBytes(this.charset)
            );
        }

        final byte[] archive = JarFileTesting.jarFile(
            "Manifest-Version: 1.0\r\n" +
                "plugin-provider-factory-className: sample.TestPlugin123\r\n" +
                "plugin-name: test-plugin-123\r\n" +
                "\r\n",
            fileToContent
        );

        // will fail if the manifest is missing required entries.
        PluginArchiveManifest.fromArchive(
            Binary.with(archive)
        );

        final SpreadsheetEnvironmentContext spreadsheetEnvironmentContext = this.spreadsheetEnvironmentContext(user);

        final Locale localeOrDefault = locale.orElse(this.defaultLocale);

        final SpreadsheetMetadata spreadsheetMetadataDefaults = SpreadsheetMetadata.NON_LOCALE_DEFAULTS.set(
            SpreadsheetMetadataPropertyName.LOCALE,
            localeOrDefault
        ).loadFromLocale(
            // new temporary instance required because this.currentLocaleContext.setLocale will fail
            this.currencyContext.setLocaleContext(
                LocaleContexts.jre(localeOrDefault)
            )
        );

        final SpreadsheetMetadataMissingComponents missing = spreadsheetMetadataDefaults.spreadsheetMetadataMissingComponents();

        final Long dateOffset = missing.getOrNull(SpreadsheetMetadataPropertyName.DATE_OFFSET);
        final Integer decimalNumberDigitCount = missing.getOrNull(SpreadsheetMetadataPropertyName.DECIMAL_NUMBER_DIGIT_COUNT);
        final Integer defaultYear = missing.getOrNull(SpreadsheetMetadataPropertyName.DEFAULT_YEAR);
        final ExpressionNumberKind expressionNumberKind = missing.getOrNull(SpreadsheetMetadataPropertyName.EXPRESSION_NUMBER_KIND);
        final Integer precision = missing.getOrNull(SpreadsheetMetadataPropertyName.PRECISION);
        final RoundingMode roundingMode = missing.getOrNull(SpreadsheetMetadataPropertyName.ROUNDING_MODE);
        final Integer twoDigitYear = missing.getOrNull(SpreadsheetMetadataPropertyName.TWO_DIGIT_YEAR);
        final Character valueSeparator = missing.getOrNull(SpreadsheetMetadataPropertyName.VALUE_SEPARATOR);

        missing.reportIfMissing();

        SpreadsheetMetadataPropertyName.DATE_OFFSET.toEnvironmentValueName()
            .setEnvironmentValue(
                dateOffset,
                spreadsheetEnvironmentContext
            );
        SpreadsheetMetadataPropertyName.DECIMAL_NUMBER_DIGIT_COUNT.toEnvironmentValueName()
            .setEnvironmentValue(
                decimalNumberDigitCount,
                spreadsheetEnvironmentContext
            );
        SpreadsheetMetadataPropertyName.DEFAULT_YEAR.toEnvironmentValueName()
            .setEnvironmentValue(
                defaultYear,
                spreadsheetEnvironmentContext
            );
        SpreadsheetMetadataPropertyName.EXPRESSION_NUMBER_KIND.toEnvironmentValueName()
            .setEnvironmentValue(
                expressionNumberKind,
                spreadsheetEnvironmentContext
            );
        SpreadsheetMetadataPropertyName.PRECISION.toEnvironmentValueName()
            .setEnvironmentValue(
                precision,
                spreadsheetEnvironmentContext
            );
        SpreadsheetMetadataPropertyName.ROUNDING_MODE.toEnvironmentValueName()
            .setEnvironmentValue(
                roundingMode,
                spreadsheetEnvironmentContext
            );
        SpreadsheetMetadataPropertyName.TWO_DIGIT_YEAR.toEnvironmentValueName()
            .setEnvironmentValue(
                twoDigitYear,
                spreadsheetEnvironmentContext
            );
        SpreadsheetMetadataPropertyName.VALUE_SEPARATOR.toEnvironmentValueName()
            .setEnvironmentValue(
                valueSeparator,
                spreadsheetEnvironmentContext
            );

        return SpreadsheetProviderContexts.spreadsheet(
            MEDIA_TYPE_DETECTOR,
            MULTIPLIER,
            Cast.to(
                this.storage(user)
            ),
            this.currencyLocaleContext,
            spreadsheetEnvironmentContext, // StorageEnvironmentContext
            this.jsonNodeMarshallUnmarshallContext(
                spreadsheetEnvironmentContext // CanParseEnvironmentValueName
            )
        );
    }

    /**
     * Starts both the http and terminal servers.
     */
    @Override
    public void start() {
        final SpreadsheetHttpServer httpServer = this.httpServer();
        final ApacheSshdServer sshdServer = this.apacheSshdServer();

        httpServer.start();
        sshdServer.start();
    }

    @Override
    public void stop() {
        try {
            this.httpServer()
                .stop();
        } finally {
            this.apacheSshdServer()
                .stop();
        }
    }

    /**
     * Creates a {@link SpreadsheetEnvironmentContext} for the given {@link EmailAddress user}. The shared / unique {@link Storage} will
     * also be fetched. The default environment properties given to the command line are set here, and may be changed
     * later by the {@link EmailAddress user}.
     */
    private SpreadsheetEnvironmentContext spreadsheetEnvironmentContext(final Optional<EmailAddress> user) {
        final EnvironmentContext environmentContext = EnvironmentContexts.map(
            CanLogs.printer(
                IndentingPrinters.hangingIndent(
                    Printers.sysOut(),
                    this.indentation
                )
            ),
            this.charset,
            this.currency,
            this.indentation,
            this.lineEnding,
            this.defaultLocale,
            this.loggingLevel,
            this.hasNow,
            user
        );

        SpreadsheetEnvironmentContext.CURRENT_WORKING_DIRECTORY.setEnvironmentValue(
            StoragePath.ROOT,
            environmentContext
        );

        if (user.isPresent()) {
            SpreadsheetEnvironmentContext.HOME_DIRECTORY.setEnvironmentValue(
                StoragePath.USERS_DIRECTORY_PREFIX.append(
                    StorageName.with(
                        user.get()
                            .value()
                    )
                ),
                environmentContext
            );
        }

        SpreadsheetEnvironmentContext.SERVER_URL.setEnvironmentValue(
            this.httpServerUrl,
            environmentContext
        );
        SpreadsheetEnvironmentContext.TIME_OFFSET.setEnvironmentValue(
            ZoneOffset.UTC,
            environmentContext
        );
        return SpreadsheetEnvironmentContexts.basic(
            this.spreadsheetMetadataContext, // SpreadsheetMetadataLoader
            this.storage(user),
            StorageEnvironmentContexts.basic(environmentContext)
        );
    }

    private final Charset charset;
    private final Currency currency;
    private final Indentation indentation;
    private final LineEnding lineEnding;
    private final Locale defaultLocale;
    private final LoggingLevel loggingLevel;
    private final Optional<EmailAddress> defaultUser;
    private final HasNow hasNow;

    /**
     * Creates a global or system {@link SpreadsheetProvider} which maybe shared given the system {@link Locale}.
     */
    private SpreadsheetProvider spreadsheetProvider() {
        final SpreadsheetFormatterProvider spreadsheetFormatterProvider = SpreadsheetFormatterProviders.spreadsheetFormatters();
        final SpreadsheetParserProvider spreadsheetParserProvider = SpreadsheetParserProviders.spreadsheetParsePattern(
            spreadsheetFormatterProvider
        );

        final SpreadsheetMetadataMissingComponents missing = HasSpreadsheetMetadataTesting.SPREADSHEET_METADATA.spreadsheetMetadataMissingComponents();

        final SpreadsheetFormatterSelector dateFormatter = missing.getOrNull(SpreadsheetMetadataPropertyName.DATE_FORMATTER);
        final SpreadsheetParserSelector dateParser = missing.getOrNull(SpreadsheetMetadataPropertyName.DATE_PARSER);

        final SpreadsheetFormatterSelector dateTimeFormatter = missing.getOrNull(SpreadsheetMetadataPropertyName.DATE_TIME_FORMATTER);
        final SpreadsheetParserSelector dateTimeParser = missing.getOrNull(SpreadsheetMetadataPropertyName.DATE_TIME_PARSER);

        final SpreadsheetFormatterSelector errorFormatter = missing.getOrNull(SpreadsheetMetadataPropertyName.ERROR_FORMATTER);

        final SpreadsheetFormatterSelector numberFormatter = missing.getOrNull(SpreadsheetMetadataPropertyName.NUMBER_FORMATTER);
        final SpreadsheetParserSelector numberParser = missing.getOrNull(SpreadsheetMetadataPropertyName.NUMBER_PARSER);

        final SpreadsheetFormatterSelector textFormatter = missing.getOrNull(SpreadsheetMetadataPropertyName.TEXT_FORMATTER);

        final SpreadsheetFormatterSelector timeFormatter = missing.getOrNull(SpreadsheetMetadataPropertyName.TIME_FORMATTER);
        final SpreadsheetParserSelector timeParser = missing.getOrNull(SpreadsheetMetadataPropertyName.TIME_PARSER);

        final ExpressionNumberKind expressionNumberKind = missing.getOrNull(SpreadsheetMetadataPropertyName.EXPRESSION_NUMBER_KIND);

        missing.reportIfMissing();

        final SpreadsheetMetadata metadata = SpreadsheetMetadata.EMPTY.set(
            SpreadsheetMetadataPropertyName.LOCALE,
            this.defaultLocale
        ).set(
            SpreadsheetMetadataPropertyName.DATE_FORMATTER,
            dateFormatter
        ).set(
            SpreadsheetMetadataPropertyName.DATE_PARSER,
            dateParser
        ).set(
            SpreadsheetMetadataPropertyName.DATE_TIME_FORMATTER,
            dateTimeFormatter
        ).set(
            SpreadsheetMetadataPropertyName.DATE_TIME_PARSER,
            dateTimeParser
        ).set(
            SpreadsheetMetadataPropertyName.ERROR_FORMATTER,
            errorFormatter
        ).set(
            SpreadsheetMetadataPropertyName.NUMBER_FORMATTER,
            numberFormatter
        ).set(
            SpreadsheetMetadataPropertyName.NUMBER_PARSER,
            numberParser
        ).set(
            SpreadsheetMetadataPropertyName.TEXT_FORMATTER,
            textFormatter
        ).set(
            SpreadsheetMetadataPropertyName.TIME_FORMATTER,
            timeFormatter
        ).set(
            SpreadsheetMetadataPropertyName.TIME_PARSER,
            timeParser
        );

        return SpreadsheetProviders.basic(
            SpreadsheetComparatorProviders.spreadsheetComparators(),
            SpreadsheetConvertersConverterProviders.spreadsheetConverters(
                (ProviderContext p) ->
                    metadata.dateTimeConverter(
                        spreadsheetFormatterProvider,
                        spreadsheetParserProvider,
                        HasSpreadsheetMetadataTesting.PROVIDER_CONTEXT
                    )
            ), // converterProvider
            SpreadsheetCurrencyExchangeRaterProviders.spreadsheetCurrency(
                expressionNumberKind::parse
            ),
            SpreadsheetExporterProviders.spreadsheetExport(),
            SpreadsheetExpressionFunctionProviders.expressionFunctionProvider(SpreadsheetExpressionFunctions.NAME_CASE_SENSITIVITY),
            spreadsheetFormatterProvider,
            FormHandlerProviders.validation(),
            SpreadsheetImporterProviders.spreadsheetImport(),
            spreadsheetParserProvider,
            ValidatorProviders.validators()
        );
    }

    private final SpreadsheetProvider spreadsheetProvider;

    /**
     * Creates a new {@link TerminalContext}, whenever a user connects via SSH.
     */
    private TerminalContext terminalContext(final String expression,
                                            final TerminalContext apacheSshdServerTerminalContext) {
        final TerminalContext terminalContext = TerminalContexts.basic(
            apacheSshdServerTerminalContext.terminalId(),
            apacheSshdServerTerminalContext::isTerminalOpen,
            apacheSshdServerTerminalContext.input(),
            apacheSshdServerTerminalContext.output(),
            apacheSshdServerTerminalContext.error(),
            this::evaluateTerminalExpression,
            apacheSshdServerTerminalContext::exitTerminal,
            apacheSshdServerTerminalContext // StorageEnvironmentContext
        );

        try {
            final Object value = terminalContext.evaluate(expression);
        } catch (final RuntimeException cause) {
            cause.printStackTrace(); // TODO remove later, leave for now
            throw cause;
        }
        return terminalContext;
    }

    /**
     * Creates a new {@link SpreadsheetEnvironmentContext} for a new terminal connection. Note the environment
     * will need to be cloned and have the actual {@link EmailAddress user} and {@link Storage} set.
     */
    private SpreadsheetEnvironmentContext terminalSpreadsheetEnvironmentContext() {
        final SpreadsheetEnvironmentContext spreadsheetEnvironmentContext = this.spreadsheetEnvironmentContext(
            EnvironmentContext.ANONYMOUS // initial context has no user, user will be set by ApacheSshdServer
        );

        // copy SpreadsheetEnvironmentContextFactory required EnvironmentValueNames
        final SpreadsheetMetadata spreadsheetMetadata = SpreadsheetMetadata.NON_LOCALE_DEFAULTS.set(
            SpreadsheetMetadataPropertyName.LOCALE,
            this.defaultLocale
        ).loadFromLocale(
            this.currencyLocaleContext
        );

        for (final EnvironmentValueName<?> environmentValueName : SpreadsheetEnvironmentContextFactory.ENVIRONMENT_VALUE_NAMES) {

            // hardcode CONVERTER and FUNCTIONS for now
            if(environmentValueName.equals(SpreadsheetEnvironmentContextFactory.CONVERTER)) {
                spreadsheetEnvironmentContext.setEnvironmentValue(
                    SpreadsheetEnvironmentContextFactory.CONVERTER,
                    spreadsheetMetadata.getOrFail(SpreadsheetMetadataPropertyName.SCRIPTING_CONVERTER)
                );
                continue;
            }
            if(environmentValueName.equals(SpreadsheetEnvironmentContextFactory.FUNCTIONS)) {
                spreadsheetEnvironmentContext.setEnvironmentValue(
                    SpreadsheetEnvironmentContextFactory.FUNCTIONS,
                    SpreadsheetExpressionFunctionProviders.TERMINAL
                );
                continue;
            }

            // dont copy
            if(environmentValueName.equals(SpreadsheetEnvironmentContextFactory.LOCALE)) {
                continue;
            }

            spreadsheetEnvironmentContext.setEnvironmentValue(
                environmentValueName,
                Cast.to(
                    spreadsheetMetadata.getOrFail(
                        SpreadsheetMetadataPropertyName.fromEnvironmentValueName(environmentValueName)
                    )
                )
            );
        }

        spreadsheetEnvironmentContext.setLineEnding(LineEnding.TERMINAL);
        spreadsheetEnvironmentContext.setTimeOffset(ZoneOffset.UTC);

        return SpreadsheetEnvironmentContexts.readOnly(
            Predicates.always(), // all values are readonly
            spreadsheetEnvironmentContext
        );
    }

    private final CurrencyContext currencyContext;

    private final CurrencyLocaleContext currencyLocaleContext;

    private final LocaleContext localeContext;
}
