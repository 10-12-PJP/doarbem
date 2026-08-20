const menuButton = document.getElementById("menuButton");
const headerMenu = document.getElementById("nav");
const mobileMenuMedia = window.matchMedia("(max-width: 800px)");

function isMobileMenu() {
  return mobileMenuMedia.matches;
}

function updateMobileMenuAccessibility(isOpen) {
  if (!headerMenu) return;

  const isHidden = isMobileMenu() && !isOpen;
  headerMenu.setAttribute("aria-hidden", String(isHidden));

  if (isHidden) headerMenu.setAttribute("inert", "");
  else headerMenu.removeAttribute("inert");
}

function closeNestedHeaderMenus() {
  if (!headerMenu) return;

  headerMenu.querySelectorAll('[aria-expanded="true"]').forEach((control) => {
    const controlledId = control.getAttribute("aria-controls");
    const controlledElement = controlledId
      ? document.getElementById(controlledId)
      : null;

    control.setAttribute("aria-expanded", "false");
    controlledElement?.classList.remove("open");
    controlledElement?.setAttribute("aria-hidden", "true");
  });
}

function closeMobileMenu({ restoreFocus = false } = {}) {
  if (!menuButton || !headerMenu) return;

  const wasOpen = headerMenu.classList.contains("open");
  headerMenu.classList.remove("open");
  menuButton.setAttribute("aria-expanded", "false");
  menuButton.setAttribute("aria-label", "Abrir menu");
  updateMobileMenuAccessibility(false);
  closeNestedHeaderMenus();
  headerMenu.dispatchEvent(new CustomEvent("header-menu:closed"));
  syncPageScrollLock();

  if (wasOpen && restoreFocus) menuButton.focus();
}

function openMobileMenu() {
  if (!menuButton || !headerMenu || !isMobileMenu()) return;

  headerMenu.classList.add("open");
  menuButton.setAttribute("aria-expanded", "true");
  menuButton.setAttribute("aria-label", "Fechar menu");
  updateMobileMenuAccessibility(true);
  syncPageScrollLock();

  window.setTimeout(() => {
    const firstMenuItem = headerMenu.querySelector(
      ".nav-link, .header-actions a, .header-actions button",
    );
    firstMenuItem?.focus();
  }, 50);
}

if (menuButton && headerMenu) {
  updateMobileMenuAccessibility(false);

  menuButton.addEventListener("click", () => {
    if (headerMenu.classList.contains("open")) {
      closeMobileMenu();
    } else {
      openMobileMenu();
    }
  });

  headerMenu
    .querySelectorAll(".nav-link, .header-actions a, [data-menu-close]")
    .forEach((item) => {
      item.addEventListener("click", () => closeMobileMenu());
    });

  document.addEventListener("click", (event) => {
    if (!headerMenu.classList.contains("open")) return;
    if (!(event.target instanceof Node)) return;
    if (
      headerMenu.contains(event.target) ||
      menuButton.contains(event.target)
    ) {
      return;
    }

    closeMobileMenu();
  });

  const handleMenuBreakpointChange = () => {
    closeMobileMenu();
    updateMobileMenuAccessibility(false);
  };

  if (typeof mobileMenuMedia.addEventListener === "function") {
    mobileMenuMedia.addEventListener("change", handleMenuBreakpointChange);
  } else {
    mobileMenuMedia.addListener(handleMenuBreakpointChange);
  }
}

const sectionNavLinks = Array.from(
  document.querySelectorAll('.nav-link[href^="#"]'),
);
const observedSections = sectionNavLinks
  .map((link) => document.querySelector(link.getAttribute("href")))
  .filter(Boolean);

function setActiveNavigation(sectionId, updateHash = false) {
  const activeLink = sectionNavLinks.find(
    (link) => link.getAttribute("href") === `#${sectionId}`,
  );
  if (!activeLink) return;

  sectionNavLinks.forEach((link) => {
    link.classList.remove("active");
    link.removeAttribute("aria-current");
  });

  activeLink.classList.add("active");
  activeLink.setAttribute("aria-current", "location");

  if (updateHash && window.location.hash !== `#${sectionId}`) {
    window.history.replaceState(null, "", `#${sectionId}`);
  }
}

if (sectionNavLinks.length > 0 && observedSections.length > 0) {
  const prefersReducedMotion = window.matchMedia(
    "(prefers-reduced-motion: reduce)",
  );

  sectionNavLinks.forEach((link) => {
    link.addEventListener("click", (event) => {
      const sectionId = link.getAttribute("href").slice(1);
      const section = document.getElementById(sectionId);
      if (!section) return;

      event.preventDefault();
      setActiveNavigation(sectionId, true);
      section.scrollIntoView({
        behavior: prefersReducedMotion.matches ? "auto" : "smooth",
        block: "start",
      });
    });
  });

  const initialSectionId = window.location.hash.slice(1);
  if (document.getElementById(initialSectionId)) {
    setActiveNavigation(initialSectionId);
  } else {
    setActiveNavigation(observedSections[0].id);
  }

  if ("IntersectionObserver" in window) {
    const visibleSections = new Map();
    const headerHeight =
      document.querySelector(".header")?.getBoundingClientRect().height || 0;

    const sectionObserver = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) visibleSections.set(entry.target.id, entry);
          else visibleSections.delete(entry.target.id);
        });

        const closestSection = Array.from(visibleSections.values()).sort(
          (first, second) =>
            Math.abs(first.boundingClientRect.top - headerHeight) -
            Math.abs(second.boundingClientRect.top - headerHeight),
        )[0];

        if (closestSection) setActiveNavigation(closestSection.target.id);
      },
      {
        rootMargin: `-${Math.ceil(headerHeight + 1)}px 0px -55% 0px`,
        threshold: [0, 0.1, 0.25, 0.5, 0.75, 1],
      },
    );

    observedSections.forEach((section) => sectionObserver.observe(section));
  }
}

const currentYear = document.getElementById("currentYear");

if (currentYear) {
  currentYear.textContent = new Date().getFullYear();
}

let activeModal = null;
const modalTriggers = new WeakMap();

function syncPageScrollLock() {
  const hasOpenModal = document.querySelector(".modal-overlay.open");
  const hasOpenPanel = document.querySelector(".filters-panel.open");
  const hasOpenMenu = document.querySelector(".header-menu.open");

  document.body.style.overflow =
    hasOpenModal || hasOpenPanel || hasOpenMenu ? "hidden" : "";
}

function getFocusableElements(container) {
  return Array.from(
    container.querySelectorAll(
      'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])',
    ),
  ).filter((element) => !element.hidden && element.offsetParent !== null);
}

function openModal(modal, trigger = document.activeElement) {
  if (!modal) return;

  if (activeModal && activeModal !== modal) {
    closeModal(activeModal, false);
  }

  if (trigger instanceof HTMLElement) {
    modalTriggers.set(modal, trigger);
  }

  modal.classList.add("open");
  modal.setAttribute("aria-hidden", "false");
  activeModal = modal;
  syncPageScrollLock();

  const modalContent = modal.querySelector(".modal") || modal;
  if (!modalContent.hasAttribute("tabindex")) {
    modalContent.setAttribute("tabindex", "-1");
  }

  window.setTimeout(() => {
    const firstFocusable = getFocusableElements(modalContent)[0];
    (firstFocusable || modalContent).focus();
  }, 50);
}

function closeModal(modal, restoreFocus = true) {
  if (!modal) return;

  modal.classList.remove("open");
  modal.setAttribute("aria-hidden", "true");
  if (activeModal === modal) activeModal = null;
  syncPageScrollLock();

  modal.dispatchEvent(new CustomEvent("modal:closed"));

  if (restoreFocus) {
    const trigger = modalTriggers.get(modal);
    if (trigger?.isConnected) trigger.focus();
  }
}

document.addEventListener("click", (event) => {
  if (!(event.target instanceof Element)) return;

  const closeButton = event.target.closest("[data-close-modal]");

  if (closeButton) {
    closeModal(closeButton.closest(".modal-overlay"));
    return;
  }

  if (event.target.matches(".modal-overlay.open")) {
    closeModal(event.target);
  }
});

document.addEventListener("keydown", (event) => {
  if (event.key === "Escape") {
    if (activeModal) {
      closeModal(activeModal);
      return;
    }

    if (headerMenu?.classList.contains("open")) {
      closeMobileMenu({ restoreFocus: true });
    }
  }

  if (event.key !== "Tab" || !activeModal) return;

  const modalContent = activeModal.querySelector(".modal") || activeModal;
  const focusableElements = getFocusableElements(modalContent);

  if (focusableElements.length === 0) {
    event.preventDefault();
    modalContent.focus();
    return;
  }

  const firstElement = focusableElements[0];
  const lastElement = focusableElements[focusableElements.length - 1];

  if (event.shiftKey && document.activeElement === firstElement) {
    event.preventDefault();
    lastElement.focus();
  } else if (!event.shiftKey && document.activeElement === lastElement) {
    event.preventDefault();
    firstElement.focus();
  }
});
