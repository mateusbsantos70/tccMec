package br.senai.autoagenda;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Guarda as fotos e vídeos enviados pelo cliente numa pasta do computador (autoagenda.uploads.dir),
 * dentro de uma subpasta com o número do agendamento. Só a oficina consegue ver os arquivos.
 */
@Service
public class MidiaService {
    public static final int MAX_ARQUIVOS = 5;
    public static final long MAX_BYTES = 20L * 1024 * 1024;

    /** Tipos aceitos e a extensão que o arquivo recebe ao ser guardado. */
    private static final Map<String, String> EXTENSOES = Map.of(
            "image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp",
            "video/mp4", ".mp4", "video/quicktime", ".mov");

    private static final Map<String, String> TIPOS_POR_EXTENSAO = Map.of(
            "jpg", "image/jpeg", "png", "image/png", "webp", "image/webp",
            "mp4", "video/mp4", "mov", "video/quicktime");

    /** Nome gerado pelo sistema: 1_<uuid>.jpg. Qualquer outro nome é recusado (evita acessar outras pastas). */
    private static final Pattern NOME_VALIDO = Pattern.compile("[0-9]{1,2}_[0-9a-f\\-]{36}\\.(jpg|png|webp|mp4|mov)");

    private final Path pasta;

    public MidiaService(@Value("${autoagenda.uploads.dir:uploads}") String pasta) {
        this.pasta = Paths.get(pasta).toAbsolutePath().normalize();
    }

    /** Confere os arquivos antes de agendar. Devolve só os que não estão vazios. */
    public List<MultipartFile> validar(List<MultipartFile> arquivos) {
        List<MultipartFile> lista = new ArrayList<>();
        if (arquivos != null) {
            for (MultipartFile f : arquivos) {
                if (f != null && !f.isEmpty()) lista.add(f);
            }
        }
        if (lista.size() > MAX_ARQUIVOS)
            throw new RegraNegocioException("Envie no máximo " + MAX_ARQUIVOS + " arquivos.");
        for (MultipartFile f : lista) {
            String ext = extensaoDe(f);
            if (ext == null)
                throw new RegraNegocioException("Tipo de arquivo não aceito. Envie fotos (JPG, PNG, WEBP) ou vídeos (MP4, MOV).");
            if (f.getSize() > MAX_BYTES)
                throw new RegraNegocioException("Cada arquivo pode ter no máximo 20 MB.");
            if (!assinaturaConfere(f, ext))
                throw new RegraNegocioException("O arquivo \"" + nomeSeguro(f) + "\" não parece ser " + tipoAmigavel(ext) + " de verdade.");
        }
        return lista;
    }

    /** Guarda os arquivos (já validados) do agendamento. */
    public void salvar(Long agendamentoId, List<MultipartFile> arquivos) {
        if (arquivos.isEmpty()) return;
        Path dir = pasta.resolve(String.valueOf(agendamentoId)).normalize();
        try {
            Files.createDirectories(dir);
            int numero = 1;
            for (MultipartFile f : arquivos) {
                String ext = extensaoDe(f);
                Path destino = dir.resolve(numero + "_" + UUID.randomUUID() + ext);
                try (InputStream in = f.getInputStream()) {
                    Files.copy(in, destino);
                }
                numero++;
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível guardar os arquivos do cliente.", e);
        }
    }

    /** Nomes dos arquivos guardados de um agendamento (na ordem em que foram enviados). */
    public List<String> listar(Long agendamentoId) {
        Path dir = pasta.resolve(String.valueOf(agendamentoId)).normalize();
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> s = Files.list(dir)) {
            return s.map(p -> p.getFileName().toString())
                    .filter(n -> NOME_VALIDO.matcher(n).matches())
                    .sorted()
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    /** Caminho de um arquivo, depois de conferir que o nome é válido e que está dentro da pasta de uploads. */
    public Path arquivo(Long agendamentoId, String nome) {
        if (nome == null || !NOME_VALIDO.matcher(nome).matches())
            throw new RecursoNaoEncontradoException("Arquivo não encontrado.");
        Path p = pasta.resolve(String.valueOf(agendamentoId)).resolve(nome).normalize();
        if (!p.startsWith(pasta) || !Files.isRegularFile(p))
            throw new RecursoNaoEncontradoException("Arquivo não encontrado.");
        return p;
    }

    /** Tipo (Content-Type) a partir da extensão do nome guardado. */
    public String tipoDe(String nome) {
        String ext = nome.substring(nome.lastIndexOf('.') + 1);
        return TIPOS_POR_EXTENSAO.getOrDefault(ext, "application/octet-stream");
    }

    // ---- auxiliares ----

    /** Extensão correspondente ao tipo informado pelo navegador, ou null se o tipo não for aceito. */
    private static String extensaoDe(MultipartFile f) {
        String tipo = f.getContentType();
        return tipo == null ? null : EXTENSOES.get(tipo);
    }

    /** Confere os primeiros bytes do arquivo para ver se é mesmo imagem/vídeo (não só o nome ou o tipo informado). */
    private boolean assinaturaConfere(MultipartFile f, String ext) {
        byte[] h;
        try (InputStream in = f.getInputStream()) {
            h = in.readNBytes(12);
        } catch (IOException e) {
            return false;
        }
        if (h.length < 12) return false;
        switch (ext) {
            case ".jpg":
                return (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8;
            case ".png":
                return (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case ".webp":
                return h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                        && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            case ".mp4":
            case ".mov":
                return h[4] == 'f' && h[5] == 't' && h[6] == 'y' && h[7] == 'p';
            default:
                return false;
        }
    }

    private static String tipoAmigavel(String ext) {
        return (ext.equals(".mp4") || ext.equals(".mov")) ? "um vídeo" : "uma imagem";
    }

    private static String nomeSeguro(MultipartFile f) {
        String n = f.getOriginalFilename();
        if (n == null || n.isBlank()) return "arquivo";
        return n.length() > 40 ? n.substring(0, 40) : n;
    }
}
