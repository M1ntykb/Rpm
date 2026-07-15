import type { Directive } from 'vue';

const ripple: Directive = {
  mounted(el: HTMLElement) {
    el.style.position = el.style.position || 'relative';
    el.style.overflow = 'hidden';
    el.addEventListener('click', (e: MouseEvent) => {
      const rect = el.getBoundingClientRect();
      const size = Math.max(rect.width, rect.height);
      const x = e.clientX - rect.left - size / 2;
      const y = e.clientY - rect.top - size / 2;
      const span = document.createElement('span');
      span.className = 'v-ripple-effect';
      span.style.cssText = `
        position: absolute; left: ${x}px; top: ${y}px;
        width: ${size}px; height: ${size}px;
        border-radius: 50%; background: rgba(255,255,255,0.4);
        transform: scale(0); animation: ripple-anim 0.6s ease-out;
        pointer-events: none;
      `;
      el.appendChild(span);
      setTimeout(() => span.remove(), 600);
    });
  }
};

export default ripple;
