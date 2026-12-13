package com.usta.inventory_b.controllers;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.models.services.ProductService;
import jakarta.validation.Valid;
import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.mime.MultipartEntityBuilder;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.json.JSONObject;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;


@Controller
@RequestMapping("/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    @Value("${IMGBB_API_KEY:}")
    private String imgbbApiKey;

    @GetMapping
    public String viewProducts(Model model,
                               @RequestParam(required = false) Long idProd,
                               @RequestParam(required = false) String nombreProd,
                               @RequestParam(required = false) String categoria,
                               @RequestParam(required = false) String marca) {
        List<ProductEntity> products = productService.filterProducts(nombreProd,categoria,marca,idProd);
        model.addAttribute("activeMenu", "products");
        model.addAttribute("products", products);
        model.addAttribute("idProd", idProd);
        model.addAttribute("nombreProd", nombreProd);
        model.addAttribute("categoria", categoria);
        model.addAttribute("marca", marca);
        model.addAttribute("lowStockCount", products.stream().filter(ProductEntity::isLowStock).count());
        model.addAttribute("lowStockThreshold", ProductEntity.LOW_STOCK_THRESHOLD);
        return "products/listProducts";
    }

    /* -------------------------------------------- */

    @GetMapping("/new")
    public String ShowCreateForm(Model model) {
        model.addAttribute("product", new ProductEntity());
        prepareProductForm(model, "Create Product", "/products/new", "Save", false);
        return "products/newProduct";
    }

    @PostMapping("/new")
    public String saveProduct(@Valid @ModelAttribute("product")
                                  ProductEntity product,
                              BindingResult result,
                              @RequestParam("foto")MultipartFile foto,
                              Model model,
                              RedirectAttributes redirectAttributes){
        prepareProductForm(model, "Create Product", "/products/new", "Save", false);
        if (foto == null || foto.isEmpty()){
            result.rejectValue("fotoUrl","foto.required", "You must upload a product image");
        }

        if (result.hasErrors()){
            return "products/newProduct";
        }
        String imageUrl;
        try {
            imageUrl = saveImage(foto);
        } catch (IOException e) {
            model.addAttribute("ErrorImagen", e.getMessage());
            return "products/newProduct";
        }

        if (imageUrl == null || imageUrl.isBlank()){
            model.addAttribute("ErrorImagen", "The image could not be uploaded");
            return "products/newProduct";
        }

        product.setFotoUrl(imageUrl);
        productService.save(product);
        redirectAttributes.addFlashAttribute("mensajeExito", "Product save successfully");
        return "redirect:/products";

    }

    @GetMapping("/detail/{id}")
    public String viewProductDetail(@PathVariable("id") Long id, Model model) {
        model.addAttribute("product", productService.findById(id));
        model.addAttribute("activeMenu", "products");
        return "products/detailProduct";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable("id") Long id, Model model) {
        ProductEntity product = productService.findById(id);
        model.addAttribute("product", product);
        prepareProductForm(model, "Edit Product", "/products/edit/" + id, "Update", true);
        return "products/newProduct";
    }

    @PostMapping("/edit/{id}")
    public String updateProduct(@PathVariable("id") Long id,
                                @Valid @ModelAttribute("product") ProductEntity product,
                                BindingResult result,
                                @RequestParam("foto") MultipartFile foto,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        ProductEntity existingProduct = productService.findById(id);
        prepareProductForm(model, "Edit Product", "/products/edit/" + id, "Update", true);

        if (result.hasErrors()) {
            product.setIdProd(id);
            product.setFotoUrl(existingProduct.getFotoUrl());
            return "products/newProduct";
        }

        existingProduct.setNombreProd(product.getNombreProd());
        existingProduct.setEstadoProd(product.getEstadoProd());
        existingProduct.setCategoria(product.getCategoria());
        existingProduct.setMarca(product.getMarca());
        existingProduct.setPrecio(product.getPrecio());
        existingProduct.setStock(product.getStock());

        if (foto != null && !foto.isEmpty()) {
            try {
                existingProduct.setFotoUrl(saveImage(foto));
            } catch (IOException e) {
                model.addAttribute("ErrorImagen", e.getMessage());
                product.setIdProd(id);
                product.setFotoUrl(existingProduct.getFotoUrl());
                return "products/newProduct";
            }
        }

        productService.save(existingProduct);
        redirectAttributes.addFlashAttribute("mensajeExito", "Product updated successfully");
        return "redirect:/products";
    }

    /** Inactive products stay in the inventory and in old sales but can no longer be sold. */
    @PostMapping("/toggle/{id}")
    public String toggleStatus(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        ProductEntity product = productService.toggleStatus(id);
        redirectAttributes.addFlashAttribute("mensajeExito",
                product.getNombreProd() + (product.isActive() ? " activated" : " deactivated"));
        return "redirect:/products";
    }

    @PostMapping("/delete/{id}")
    public String deleteProduct(@PathVariable("id") Long id,
                                RedirectAttributes redirectAttributes){
        try {
            productService.delete(id);
            redirectAttributes.addFlashAttribute("mensajeExito", "Product deleted successfully");
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("mensajeError",
                    "The product cannot be deleted because it is linked to one or more sales. Deactivate it instead.");
        }
        return "redirect:/products";
    }

    private String saveImage(MultipartFile imagen) throws IOException {
        if (imgbbApiKey.isBlank()) {
            throw new IOException("Image upload is not configured. Set the IMGBB_API_KEY environment variable.");
        }
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost httpPost=new HttpPost("https://api.imgbb.com/1/upload");
            MultipartEntityBuilder builder= MultipartEntityBuilder.create();
            builder.addTextBody("key", imgbbApiKey, ContentType.TEXT_PLAIN);
            builder.addBinaryBody("image", imagen.getInputStream(),ContentType.DEFAULT_BINARY, imagen.getOriginalFilename());

            HttpEntity multipart = builder.build();
            httpPost.setEntity(multipart);

            HttpResponse response = httpClient.execute(httpPost);
            HttpEntity responseEntity = response.getEntity();
            String responseString = responseEntity != null ? EntityUtils.toString(responseEntity) : "";

            if (response.getStatusLine().getStatusCode() != 200){
                throw new IOException("Image upload failed. Status: " +
                        response.getStatusLine().getStatusCode() + ". Response: " + responseString);
            }

            JSONObject jsonResponse =new JSONObject(responseString);
            if (!jsonResponse.optBoolean("success")){
                throw new IOException("Image upload failed. Response: " + responseString);
            }

            JSONObject data =jsonResponse.getJSONObject("data");
            return data.getString("url");
        }
    }

    private void prepareProductForm(Model model, String title, String formAction,
                                    String submitLabel, boolean imageOptional) {
        model.addAttribute("activeMenu", "products");
        model.addAttribute("title", title);
        model.addAttribute("formAction", formAction);
        model.addAttribute("submitLabel", submitLabel);
        model.addAttribute("imageOptional", imageOptional);
    }

}
