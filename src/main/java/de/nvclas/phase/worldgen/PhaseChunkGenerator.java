package de.nvclas.phase.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.nvclas.phase.Phase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * DER CHUNK-GENERATOR MIT "SCHLUCKAUF".
 *
 * <p><b>Hintergrund:</b> Ein Chunk-Generator ist das Bauteil, das die Welt Chunk für Chunk (16x16 Blöcke
 * breit) erzeugt. Der Vanilla-{@link NoiseBasedChunkGenerator} berechnet das Gelände aus den Dichtefunktionen
 * (siehe {@link PhaseDensityFunctions}). Die Erzeugung läuft in Stufen, jeweils für einen ganzen Chunk:
 * <ol>
 *   <li>Biome festlegen</li>
 *   <li>Gelände aus Rauschen füllen ({@code fillFromNoise}) <- hier greifen wir ein</li>
 *   <li>Oberfläche (Gras/Erde, "Surface Rules")</li>
 *   <li>Carver (Höhlen, Schluchten)</li>
 *   <li>Features (Bäume, Flüsse, Würfel ...)</li>
 * </ol>
 *
 * <p><b>Unser Trick:</b> Direkt nachdem das Gelände eines Chunks fertig ist, schreiben wir manchmal dessen
 * Blöcke um (Chunk fehlt, zu hoch, zu tief, auf dem Kopf, verschmiert). Weil echte Blöcke verschoben werden,
 * liegen die Kanten exakt auf der Chunk-Grenze. Alles Spätere (Oberfläche, Carver, Features) sieht schon das
 * geglitchte Gelände und passt sich ihm an, z.B. wächst Gras auch auf einem verschobenen Chunk.
 */
public class PhaseChunkGenerator extends NoiseBasedChunkGenerator {
    /**
     * Der Codec beschreibt, wie der Generator als JSON gespeichert und gelesen wird: ein "biome_source" und ein
     * "settings"-Eintrag (unsere NoiseSettings). Das ist dasselbe Format wie beim Vanilla-Generator.
     * Registriert wird er in {@code PhaseChunkGenerators}.
     */
    public static final MapCodec<PhaseChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.biomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(generator -> generator.settings)
    ).apply(instance, instance.stable(PhaseChunkGenerator::new)));

    /**
     * Name der Zufallsquelle. Aus Weltseed + diesem Namen + Chunk-Position entstehen die Zufallszahlen eines
     * Chunks. Dadurch sieht jede Welt anders aus, aber derselbe Chunk wird in derselben Welt immer gleich
     * geglitcht (wichtig, sonst würden Nachbar-Chunks nicht zusammenpassen).
     */
    private static final ResourceLocation GLITCH_RANDOM = ResourceLocation.fromNamespaceAndPath(Phase.MODID,
            "chunk_glitch");
    /**
     * Wahrscheinlichkeit (0 bis 1), dass ein Chunk geglitcht wird: überall in der Dimension (0.04 = 4 %).
     */
    private static final double BASE_CHANCE = 0.04;
    /**
     * Dieselbe Wahrscheinlichkeit im Corrupted-Chunks-Biom (0.8 = 80 %).
     */
    private static final double CORRUPTED_CHANCE = 0.8;
    /**
     * So viele Blöcke wird ein Chunk beim Glitch "hoch" oder "tief" mindestens bzw. höchstens verschoben.
     */
    private static final int MIN_SHIFT = 20;
    private static final int MAX_SHIFT = 70;
    /**
     * Beim Glitch "verschmiert" wird die Gelände-Scheibe auf dieser Höhe auf die ganze Höhe kopiert.
     * Knapp unter der Inseloberfläche, damit überall dort Säulen entstehen, wo Land ist.
     */
    private static final int SMEAR_Y = PhaseDensityFunctions.TOP_Y - 20;
    /**
     * Die zwei Heightmaps ("höchster Block pro Spalte"), die während der Geländeerzeugung gelten.
     * Oberfläche und Features lesen daraus, wo der Boden ist.
     */
    private static final List<Heightmap.Types> HEIGHTMAPS = List.of(Heightmap.Types.OCEAN_FLOOR_WG,
            Heightmap.Types.WORLD_SURFACE_WG);

    /**
     * Die Einstellungen (unsere NoiseSettings). Die Elternklasse speichert sie privat, wir brauchen sie für den
     * Codec noch einmal.
     */
    private final Holder<NoiseGeneratorSettings> settings;

    public PhaseChunkGenerator(BiomeSource biomeSource, Holder<NoiseGeneratorSettings> settings) {
        super(biomeSource, settings);
        this.settings = settings;
    }

    /**
     * Sagt dem Spiel, welcher Codec zu diesem Generator gehört (siehe {@link #CODEC}).
     */
    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    /**
     * Wird vom Spiel für jeden Chunk aufgerufen, um das Gelände zu füllen. Es läuft in einem Hintergrund-Thread
     * und liefert ein "CompletableFuture": ein Versprechen, dass der Chunk irgendwann fertig ist.
     */
    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState,
            StructureManager structureManager, ChunkAccess chunk) {
        // Erst das normale Gelände (super), dann hängen wir unseren Schluckauf an ("thenApply" = sobald der
        // Chunk fertig ist, führe das hier mit ihm aus).
        return super.fillFromNoise(blender, randomState, structureManager, chunk)
                .thenApply(filled -> glitch(filled, randomState));
    }

    /**
     * Entscheidet für diesen Chunk, ob er geglitcht wird, und führt es aus.
     */
    private ChunkAccess glitch(ChunkAccess chunk, RandomState randomState) {
        ChunkPos chunkPos = chunk.getPos();
        RandomSource random = randomState.getOrCreateRandomFactory(GLITCH_RANDOM).at(chunkPos.x, 0, chunkPos.z);

        // Biome sind zu diesem Zeitpunkt schon bekannt (Stufe 1). Wir fragen das Biom in der Chunk-Mitte ab.
        // QuartPos: Biome werden in 4x4x4-Blöcke großen Würfeln gespeichert, daher die Umrechnung von Blöcken.
        Holder<Biome> biome = chunk.getNoiseBiome(QuartPos.fromBlock(chunkPos.getMiddleBlockX()),
                QuartPos.fromBlock(PhaseDensityFunctions.TOP_Y), QuartPos.fromBlock(chunkPos.getMiddleBlockZ()));
        double chance = biome.is(PhaseBiomes.CORRUPTED_CHUNKS) ? CORRUPTED_CHANCE : BASE_CHANCE;
        if (random.nextDouble() >= chance) {
            return chunk; // kein Glitch: der Chunk bleibt, wie er ist
        }

        Glitch glitch = Glitch.pick(random);
        int shift = MIN_SHIFT + random.nextInt(MAX_SHIFT - MIN_SHIFT + 1);
        rewrite(chunk, glitch, shift);
        rebuildHeightmaps(chunk);
        return chunk;
    }

    /**
     * Schreibt jede Spalte (jedes x/z-Paar) des Chunks um. Für jede Höhe fragt die Glitch-Art, aus welcher
     * alten Höhe der neue Block stammt. Liegt die Quelle außerhalb der Welt, wird es Luft.
     * Beispiel "hoch um 30": der neue Block auf Höhe 100 ist der alte Block von Höhe 70.
     *
     * @param shift Verschiebung in Blöcken (für HOCH und TIEF)
     */
    private static void rewrite(ChunkAccess chunk, Glitch glitch, int shift) {
        int minY = chunk.getMinBuildHeight();
        int height = chunk.getHeight();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState[] old = new BlockState[height];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int i = 0; i < height; i++) {
                    old[i] = chunk.getBlockState(pos.set(x, minY + i, z));
                }
                for (int i = 0; i < height; i++) {
                    int source = glitch.source(i, height, shift, SMEAR_Y - minY);
                    BlockState state = source >= 0 && source < height ? old[source] : air;
                    if (state != old[i]) {
                        chunk.setBlockState(pos.set(x, minY + i, z), state, false);
                    }
                }
            }
        }
    }

    /**
     * Das Spiel merkt sich pro Spalte den höchsten Block (Heightmap). Oberfläche und Features nutzen das, um zu
     * wissen, wo der Boden ist. Nach dem Umschreiben stimmt es nicht mehr und muss neu berechnet werden.
     * Dafür braucht es eine frische Heightmap, denn eine vorhandene kann nur steigen, nie sinken.
     */
    private static void rebuildHeightmaps(ChunkAccess chunk) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Heightmap.Types type : HEIGHTMAPS) {
            Heightmap heightmap = new Heightmap(chunk, type);
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = chunk.getMaxBuildHeight() - 1; y >= chunk.getMinBuildHeight(); y--) {
                        if (heightmap.update(x, y, z, chunk.getBlockState(pos.set(x, y, z)))) {
                            break;
                        }
                    }
                }
            }
            chunk.setHeightmap(type, heightmap.getRawData());
        }
    }

    /**
     * Die Arten von Schluckauf. Jede Art ist nur eine Regel, {@link #source} genannt: "Aus welcher Höhe kommt
     * der Block, der jetzt auf Höhe i stehen soll?" (-1 = aus dem Nichts, also Luft).
     * Die Zahl in Klammern ist das Gewicht: Bei 100 Gewichtspunkten insgesamt ist 25 eine Chance von 25 %,
     * <em>sofern</em> ein Glitch stattfindet.
     * <p>Eigene Glitch-Art ergänzen: neuen Eintrag mit Gewicht und {@code source}-Regel anlegen und die anderen
     * Gewichte so anpassen, dass die Summe 100 bleibt.
     */
    private enum Glitch {
        /**
         * Der Chunk fehlt einfach: alles Luft.
         */
        MISSING(25) {
            @Override
            int source(int i, int height, int shift, int smearIndex) {
                return -1;
            }
        },
        /**
         * Der Chunk schwebt zu hoch (alles um "shift" Blöcke nach oben).
         */
        UP(25) {
            @Override
            int source(int i, int height, int shift, int smearIndex) {
                return i - shift;
            }
        },
        /**
         * Der Chunk ist zu tief eingesunken (alles um "shift" Blöcke nach unten).
         */
        DOWN(15) {
            @Override
            int source(int i, int height, int shift, int smearIndex) {
                return i + shift;
            }
        },
        /**
         * Der Chunk steht auf dem Kopf: oben wird unten. Inseln werden zu Kegeln, die nach oben zeigen.
         */
        FLIPPED(15) {
            @Override
            int source(int i, int height, int shift, int smearIndex) {
                return height - 1 - i;
            }
        },
        /**
         * Eine einzige Höhenscheibe wird auf jeder Höhe wiederholt: Wo dort Stein war, entsteht eine Säule
         * bis zum Himmel.
         */
        SMEARED(20) {
            @Override
            int source(int i, int height, int shift, int smearIndex) {
                return smearIndex;
            }
        };

        private final int weight;

        Glitch(int weight) {
            this.weight = weight;
        }

        /**
         * @param i          die Höhe (0 = ganz unten), für die ein Block gesucht wird
         * @param height     Gesamthöhe der Welt in Blöcken
         * @param shift      zufällige Verschiebung dieses Chunks
         * @param smearIndex Höhe der Scheibe, die verschmiert wird
         * @return die Höhe, aus der der Block stammt, oder -1 für Luft
         */
        abstract int source(int i, int height, int shift, int smearIndex);

        /**
         * Würfelt eine Glitch-Art nach Gewicht: Zahl 0 bis 99, dann die Gewichte der Reihe nach abziehen,
         * bis die Zahl unter 0 fällt.
         */
        static Glitch pick(RandomSource random) {
            int roll = random.nextInt(100);
            for (Glitch glitch : values()) {
                roll -= glitch.weight;
                if (roll < 0) {
                    return glitch;
                }
            }
            return MISSING;
        }
    }
}
