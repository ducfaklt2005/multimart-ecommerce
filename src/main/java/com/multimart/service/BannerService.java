package com.multimart.service;

import com.multimart.dto.BannerForm;
import com.multimart.exception.BusinessException;
import com.multimart.exception.NotFoundException;
import com.multimart.model.Banner;
import com.multimart.repository.BannerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BannerService {

    private final BannerRepository bannerRepository;
    private final FileStorageService fileStorageService;

    @Transactional(readOnly = true)
    public List<Banner> activeBanners() {
        return bannerRepository.findByActiveTrueOrderBySortOrderAscIdAsc();
    }

    @Transactional(readOnly = true)
    public List<Banner> all() {
        return bannerRepository.findAllByOrderBySortOrderAscIdAsc();
    }

    @Transactional(readOnly = true)
    public Banner getById(Long id) {
        return bannerRepository.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy banner"));
    }

    public BannerForm toForm(Banner b) {
        BannerForm f = new BannerForm();
        f.setId(b.getId());
        f.setTitle(b.getTitle());
        f.setSubtitle(b.getSubtitle());
        f.setLink(b.getLink());
        f.setButtonText(b.getButtonText());
        f.setSortOrder(b.getSortOrder());
        f.setActive(b.isActive());
        f.setImageUrl(b.getImageUrl());
        return f;
    }

    @Transactional
    public Banner save(BannerForm form) {
        Banner b = form.getId() == null ? new Banner() : getById(form.getId());
        b.setTitle(form.getTitle().trim());
        b.setSubtitle(trimToNull(form.getSubtitle()));
        b.setLink(trimToNull(form.getLink()));
        b.setButtonText(trimToNull(form.getButtonText()));
        b.setSortOrder(form.getSortOrder());
        b.setActive(form.isActive());
        if (!FileStorageService.isEmpty(form.getImage())) {
            String old = b.getImageUrl();
            b.setImageUrl(fileStorageService.store(form.getImage(), "banners"));
            fileStorageService.delete(old);
        } else if (form.getImageUrl() != null && !form.getImageUrl().isBlank()) {
            b.setImageUrl(form.getImageUrl().trim());
        }
        if (b.getImageUrl() == null || b.getImageUrl().isBlank()) {
            throw new BusinessException("Vui lòng chọn ảnh banner hoặc nhập URL ảnh");
        }
        return bannerRepository.save(b);
    }

    @Transactional
    public void delete(Long id) {
        Banner b = getById(id);
        bannerRepository.delete(b);
        fileStorageService.delete(b.getImageUrl());
    }

    private static String trimToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
