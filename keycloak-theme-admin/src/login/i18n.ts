import { i18nBuilder } from "keycloakify/login";
import type { ThemeName } from "../kc.gen";
import type { KcContext } from "./KcContext";

const { useI18n, ofTypeI18n } = i18nBuilder
  .withThemeName<ThemeName>()
  .withExtraLanguages({
    vi: {
      label: "Tiếng Việt",
      getMessages: () => import("./messages_vi")
    }
  })
  .build();

export { useI18n };
export type I18n = typeof ofTypeI18n;
export type { KcContext };
