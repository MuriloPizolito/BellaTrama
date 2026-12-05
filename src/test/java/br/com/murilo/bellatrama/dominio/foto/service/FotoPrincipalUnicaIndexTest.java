package br.com.murilo.bellatrama.dominio.foto.service;

import br.com.murilo.bellatrama.config.BaseRepositoryTest;
import br.com.murilo.bellatrama.dominio.foto.dto.FotoRequest;
import br.com.murilo.bellatrama.dominio.foto.dto.FotoResponse;
import br.com.murilo.bellatrama.dominio.foto.model.FotoEntity;
import br.com.murilo.bellatrama.dominio.foto.repository.FotoRepository;
import br.com.murilo.bellatrama.dominio.produto.model.ProdutoEntity;
import br.com.murilo.bellatrama.dominio.produto.repository.ProdutoRepository;
import br.com.murilo.bellatrama.factory.TestDataFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(FotoService.class)
public class FotoPrincipalUnicaIndexTest extends BaseRepositoryTest {

    @Autowired
    private FotoRepository fotoRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private FotoService fotoService;

    @Test
    @DisplayName("Não deve permitir duas fotos principais para o mesmo produto")
    void naoDevePermitirDuasFotosPrincipaisParaOMesmoProduto() {
        // given
        ProdutoEntity produto = TestDataFactory.criarProduto(true);
        produto = produtoRepository.saveAndFlush(produto);

        FotoEntity foto1 = TestDataFactory.criarFoto(produto, true);
        FotoEntity foto2 = TestDataFactory.criarFoto(produto, true);

        fotoRepository.saveAndFlush(foto1);

        // when & then
        assertThatThrownBy(() -> fotoRepository.saveAndFlush(foto2))
                .isInstanceOf(DataIntegrityViolationException.class)
                .cause()
                .isInstanceOf(org.hibernate.exception.ConstraintViolationException.class)
                .hasMessageContaining("uk_foto_principal_por_produto");
    }

    @Test
    @DisplayName("Deve substituir a foto principal ao cadastrar outra foto principal")
    void deveSubstituirFotoPrincipalAoCadastrarOutra() {
        // given
        ProdutoEntity produto = TestDataFactory.criarProduto(true);
        produto = produtoRepository.saveAndFlush(produto);

        FotoRequest primeiraFoto = new FotoRequest("https://exemplo.com/foto-1.jpg", true);

        FotoRequest segundaFoto = new FotoRequest("https://exemplo.com/foto-2.jpg", true);

        // when
        FotoResponse primeiraResposta = fotoService.cadastrar(produto.getId(), primeiraFoto);

        FotoResponse segundaResposta = fotoService.cadastrar(produto.getId(), segundaFoto);

        fotoRepository.flush();
        entityManager.clear();

        // then
        List<FotoEntity> fotos = fotoRepository.findByProdutoId(produto.getId());

        assertThat(fotos).hasSize(2);

        assertThat(fotos)
                .filteredOn(foto -> Boolean.TRUE.equals(foto.getPrincipal()))
                .hasSize(1);

        FotoEntity fotoPrincipal = fotos.stream()
                .filter(foto -> Boolean.TRUE.equals(foto.getPrincipal()))
                .findFirst()
                .orElseThrow();

        assertThat(fotoPrincipal.getId()).isEqualTo(segundaResposta.id());
        assertThat(primeiraResposta.principal()).isTrue();
    }

    @Test
    @DisplayName("Deve promover a foto substituta ao deletar a foto principal")
    void devePromoverFotoSubstitutaAoDeletarFotoPrincipal() {
        // given
        ProdutoEntity produto = TestDataFactory.criarProduto(true);
        produto = produtoRepository.saveAndFlush(produto);

        FotoRequest primeiraFoto = new FotoRequest("https://exemplo.com/foto-1.jpg", true);

        FotoRequest segundaFoto = new FotoRequest("https://exemplo.com/foto-2.jpg", false);

        FotoResponse fotoPrincipal = fotoService.cadastrar(produto.getId(), primeiraFoto);

        FotoResponse fotoSubstituta = fotoService.cadastrar(produto.getId(), segundaFoto);

        // when
        fotoService.deletar(produto.getId(), fotoPrincipal.id());

        fotoRepository.flush();
        entityManager.clear();

        // then
        List<FotoEntity> fotos = fotoRepository.findByProdutoId(produto.getId());

        assertThat(fotos).hasSize(1);

        assertThat(fotos.getFirst().getId()).isEqualTo(fotoSubstituta.id());

        assertThat(fotos.getFirst().getPrincipal()).isTrue();
    }

    @Test
    @DisplayName("Deve substituir a foto principal ao atualizar outra foto")
    void deveSubstituirFotoPrincipalAoAtualizarOutraFoto() {
        // given
        ProdutoEntity produto = TestDataFactory.criarProduto(true);
        produto = produtoRepository.saveAndFlush(produto);

        FotoResponse primeiraFoto = fotoService.cadastrar(produto.getId(), new FotoRequest("https://exemplo.com/foto-1.jpg", true));

        FotoResponse segundaFoto = fotoService.cadastrar(produto.getId(), new FotoRequest("https://exemplo.com/foto-2.jpg", false));

        entityManager.flush();
        entityManager.clear();

        FotoRequest atualizacao = new FotoRequest("https://exemplo.com/foto-2-atualizada.jpg", true);

        // when
        fotoService.atualizar(produto.getId(), segundaFoto.id(), atualizacao);

        fotoRepository.flush();
        entityManager.clear();

        // then
        List<FotoEntity> fotos = fotoRepository.findByProdutoId(produto.getId());

        assertThat(fotos).hasSize(2);

        assertThat(fotos).filteredOn(foto -> Boolean.TRUE.equals(foto.getPrincipal())).hasSize(1);

        FotoEntity fotoPrincipal = fotos.stream()
                .filter(foto -> Boolean.TRUE.equals(foto.getPrincipal())).findFirst().orElseThrow();

        assertThat(fotoPrincipal.getId()).isEqualTo(segundaFoto.id());
        assertThat(fotoPrincipal.getUrl()).isEqualTo("https://exemplo.com/foto-2-atualizada.jpg");
    }



}

