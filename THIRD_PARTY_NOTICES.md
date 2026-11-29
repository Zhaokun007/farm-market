# Third-Party Notices

This repository contains original code plus third-party photographs, dependencies and design references. The MIT licence in [LICENSE](LICENSE) applies to the original code and documentation only; it does **not** relicense third-party assets.

## Photographs

The application under `frontend/public/images/` contains 71 photographs:

- 6 home banners
- 56 product photos
- 8 category photos
- 1 scene photo

Sources:

- **Pexels License** — <https://www.pexels.com/license/>. Free to use, attribution not required but appreciated. Do not resell unmodified copies or use the photos as a logo/trademark.
- **Pixabay Content License** — <https://pixabay.com/service/license-summary/>. Free to use, attribution not required. Do not redistribute unmodified copies as a stock/wallpaper service.

The per-photo photographer/page list is in [docs/assets/素材清单.md](docs/assets/%E7%B4%A0%E6%9D%90%E6%B8%85%E5%8D%95.md). The repository stores WebP derivatives of the original downloads.

## Other design assets referenced by the material library

The original design material library (not shipped as a standalone pack in this repository) also documents:

- **Hero Patterns** by Steve Schoger — CC BY 4.0, attribution required and modifications noted: <https://heropatterns.com/>.
- **unDraw** illustrations — unDraw License; do not redistribute them as a standalone illustration pack: <https://undraw.co/license>.
- **Bootstrap Icons** — MIT: <https://icons.getbootstrap.com/>.
- **Lucide** — ISC: <https://lucide.dev/>.
- **Color Hunt** palettes — colour values used as inspiration: <https://colorhunt.co/>.

See [docs/assets/来源与许可.md](docs/assets/%E6%9D%A5%E6%BA%90%E4%B8%8E%E8%AE%B8%E5%8F%AF.md) for the full notes.

## Fonts

No web-font files are bundled and no `@font-face` or font CDN is used. The UI relies on operating-system fonts.

## Runtime dependencies

Major dependencies and their licences:

| Dependency | Licence |
| --- | --- |
| Spring Boot / Spring Framework | Apache-2.0 |
| MyBatis-Plus | Apache-2.0 |
| Hutool | Mulan PSL v2 |
| EasyExcel | Apache-2.0 |
| JJWT | Apache-2.0 |
| Lombok | MIT |
| MySQL Connector/J | GPL-2.0 + Universal FOSS Exception |
| Vue / Vue Router / Pinia | MIT |
| Vite / @vitejs/plugin-vue | MIT |
| Element Plus | MIT |
| Axios | MIT |
| Sass | MIT |

This table is a summary, not legal advice. Each dependency remains under its own upstream licence; consult the dependency's repository and `LICENSE` file for the authoritative terms. MySQL Connector/J is distributed under GPLv2 with the Universal FOSS Exception; if you plan a closed-source commercial distribution, review that exception with your legal advisor.
