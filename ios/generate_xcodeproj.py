#!/usr/bin/env python3
"""Generate Palavra.xcodeproj from the Swift sources in this folder."""
from __future__ import annotations

import hashlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent


def uid(name: str) -> str:
    return hashlib.sha1(name.encode()).hexdigest()[:24].upper()


def collect(folder: Path, suffix: str) -> list[Path]:
    return sorted(p for p in folder.rglob(f"*{suffix}") if p.is_file())


def main() -> None:
    shared = collect(ROOT / "Shared", ".swift")
    app_swift = collect(ROOT / "Palavra", ".swift")
    widget_swift = [ROOT / "PalavraWidget" / "PalavraWidget.swift", ROOT / "Shared" / "WidgetSnapshot.swift"]
    tests = collect(ROOT / "PalavraTests", ".swift")
    decks = sorted((ROOT / "Palavra" / "Resources" / "decks").glob("*.tsv"))

    file_refs: dict[str, str] = {}
    build_files: list[tuple[str, str, str]] = []

    def ref(path: Path, kind: str) -> str:
        key = str(path.relative_to(ROOT)).replace("\\", "/")
        if key not in file_refs:
            file_refs[key] = uid("ref:" + key)
        return file_refs[key]

    objects: list[str] = []

    def add_source(path: Path, target: str) -> None:
        file_id = ref(path, "sourcecode.swift")
        build_id = uid(f"build:{target}:{path}")
        build_files.append((build_id, file_id, path.name))
        objects.append(f"\t\t{build_id} /* {path.name} in Sources */ = {{isa = PBXBuildFile; fileRef = {file_id} /* {path.name} */; }};")

    def add_resource(path: Path, target: str) -> None:
        file_id = ref(path, "resource")
        build_id = uid(f"res:{target}:{path}")
        objects.append(f"\t\t{build_id} /* {path.name} in Resources */ = {{isa = PBXBuildFile; fileRef = {file_id} /* {path.name} */; }};")
        resource_builds.setdefault(target, []).append((build_id, path.name))

    resource_builds: dict[str, list[tuple[str, str]]] = {"app": [], "widget": []}
    source_builds: dict[str, list[tuple[str, str]]] = {"app": [], "widget": [], "tests": []}

    app_sources = shared + app_swift
    for path in app_sources:
        add_source(path, "app")
        source_builds["app"].append((uid(f"build:app:{path}"), path.name))
    for path in widget_swift:
        add_source(path, "widget")
        source_builds["widget"].append((uid(f"build:widget:{path}"), path.name))
    for path in tests:
        add_source(path, "tests")
        source_builds["tests"].append((uid(f"build:tests:{path}"), path.name))

    assets = ROOT / "Palavra" / "Assets.xcassets"
    privacy = ROOT / "Palavra" / "PrivacyInfo.xcprivacy"
    for path in decks + [assets, privacy]:
        add_resource(path, "app")

    known_types = {
        ".swift": "sourcecode.swift",
        ".plist": "text.plist.xml",
        ".entitlements": "text.plist.entitlements",
        ".tsv": "text",
        ".xcprivacy": "text.xml",
        ".xcassets": "folder.assetcatalog",
    }

    extra_refs = [
        ROOT / "Palavra" / "Info.plist",
        ROOT / "Palavra" / "Palavra.entitlements",
        ROOT / "PalavraWidget" / "Info.plist",
        ROOT / "PalavraWidget" / "PalavraWidget.entitlements",
        assets,
        privacy,
    ]
    for path in shared + app_swift + widget_swift + tests + decks + extra_refs:
        ref(path, "file")

    product_app = uid("product:app")
    product_widget = uid("product:widget")
    product_tests = uid("product:tests")

    for key, file_id in sorted(file_refs.items()):
        path = ROOT / key
        suffix = path.suffix if path.suffix else ""
        last = "folder.assetcatalog" if path.name.endswith(".xcassets") else known_types.get(suffix, "text")
        objects.append(
            f"\t\t{file_id} /* {path.name} */ = {{isa = PBXFileReference; lastKnownFileType = {last}; path = {key}; sourceTree = SOURCE_ROOT; }};"
        )
    objects.append(f"\t\t{product_app} /* Palavra.app */ = {{isa = PBXFileReference; explicitFileType = wrapper.application; includeInIndex = 0; path = Palavra.app; sourceTree = BUILT_PRODUCTS_DIR; }};")
    objects.append(f"\t\t{product_widget} /* PalavraWidget.appex */ = {{isa = PBXFileReference; explicitFileType = \"wrapper.app-extension\"; includeInIndex = 0; path = PalavraWidget.appex; sourceTree = BUILT_PRODUCTS_DIR; }};")
    objects.append(f"\t\t{product_tests} /* PalavraTests.xctest */ = {{isa = PBXFileReference; explicitFileType = wrapper.cfbundle; includeInIndex = 0; path = PalavraTests.xctest; sourceTree = BUILT_PRODUCTS_DIR; }};")

    def phase(name: str, items: list[tuple[str, str]], isa: str) -> str:
        ident = uid("phase:" + name)
        lines = [f"\t\t{ident} /* {name} */ = {{", f"\t\t\tisa = {isa};", "\t\t\tbuildActionMask = 2147483647;", "\t\t\tfiles = ("]
        for build_id, filename in items:
            lines.append(f"\t\t\t\t{build_id} /* {filename} */,")
        lines += ["\t\t\t);", "\t\t\trunOnlyForDeploymentPostprocessing = 0;", "\t\t};"]
        objects.append("\n".join(lines))
        return ident

    app_sources_phase = phase("AppSources", source_builds["app"], "PBXSourcesBuildPhase")
    widget_sources_phase = phase("WidgetSources", source_builds["widget"], "PBXSourcesBuildPhase")
    test_sources_phase = phase("TestSources", source_builds["tests"], "PBXSourcesBuildPhase")
    app_resources_phase = phase("AppResources", resource_builds["app"], "PBXResourcesBuildPhase")
    widget_resources_phase = phase("WidgetResources", [], "PBXResourcesBuildPhase")
    test_resources_phase = phase("TestResources", [], "PBXResourcesBuildPhase")
    app_frameworks = phase("AppFrameworks", [], "PBXFrameworksBuildPhase")
    widget_frameworks = phase("WidgetFrameworks", [], "PBXFrameworksBuildPhase")
    test_frameworks = phase("TestFrameworks", [], "PBXFrameworksBuildPhase")

    embed_id = uid("embed:widget")
    embed_build = uid("embedbuild:widget")
    objects.append(f"\t\t{embed_build} /* PalavraWidget.appex in Embed Foundation Extensions */ = {{isa = PBXBuildFile; fileRef = {product_widget} /* PalavraWidget.appex */; settings = {{ATTRIBUTES = (RemoveHeadersOnCopy, ); }}; }};")
    objects.append(
        "\n".join(
            [
                f"\t\t{embed_id} /* Embed Foundation Extensions */ = {{",
                "\t\t\tisa = PBXCopyFilesBuildPhase;",
                "\t\t\tbuildActionMask = 2147483647;",
                "\t\t\tdstPath = \"\";",
                "\t\t\tdstSubfolderSpec = 13;",
                "\t\t\tfiles = (",
                f"\t\t\t\t{embed_build} /* PalavraWidget.appex in Embed Foundation Extensions */,",
                "\t\t\t);",
                "\t\t\tname = \"Embed Foundation Extensions\";",
                "\t\t\trunOnlyForDeploymentPostprocessing = 0;",
                "\t\t};",
            ]
        )
    )

    dep_widget = uid("dep:widget")
    proxy_widget = uid("proxy:widget")
    dep_tests = uid("dep:tests")
    proxy_tests = uid("proxy:tests")
    target_app = uid("target:app")
    target_widget = uid("target:widget")
    target_tests = uid("target:tests")
    project_id = uid("project")

    objects.append(f"\t\t{proxy_widget} /* PBXContainerItemProxy */ = {{isa = PBXContainerItemProxy; containerPortal = {project_id} /* Project object */; proxyType = 1; remoteGlobalIDString = {target_widget}; remoteInfo = PalavraWidget; }};")
    objects.append(f"\t\t{dep_widget} /* PBXTargetDependency */ = {{isa = PBXTargetDependency; target = {target_widget} /* PalavraWidget */; targetProxy = {proxy_widget} /* PBXContainerItemProxy */; }};")
    objects.append(f"\t\t{proxy_tests} /* PBXContainerItemProxy */ = {{isa = PBXContainerItemProxy; containerPortal = {project_id} /* Project object */; proxyType = 1; remoteGlobalIDString = {target_app}; remoteInfo = Palavra; }};")
    objects.append(f"\t\t{dep_tests} /* PBXTargetDependency */ = {{isa = PBXTargetDependency; target = {target_app} /* Palavra */; targetProxy = {proxy_tests} /* PBXContainerItemProxy */; }};")

    group_root = uid("group:root")
    group_products = uid("group:products")
    objects.append(
        "\n".join(
            [
                f"\t\t{group_products} /* Products */ = {{",
                "\t\t\tisa = PBXGroup;",
                "\t\t\tchildren = (",
                f"\t\t\t\t{product_app} /* Palavra.app */,",
                f"\t\t\t\t{product_widget} /* PalavraWidget.appex */,",
                f"\t\t\t\t{product_tests} /* PalavraTests.xctest */,",
                "\t\t\t);",
                "\t\t\tname = Products;",
                "\t\t\tsourceTree = \"<group>\";",
                "\t\t};",
            ]
        )
    )
    children = "\n".join(f"\t\t\t\t{file_id} /* {Path(key).name} */," for key, file_id in sorted(file_refs.items()))
    objects.append(
        "\n".join(
            [
                f"\t\t{group_root} = {{",
                "\t\t\tisa = PBXGroup;",
                "\t\t\tchildren = (",
                children,
                f"\t\t\t\t{group_products} /* Products */,",
                "\t\t\t);",
                "\t\t\tsourceTree = \"<group>\";",
                "\t\t};",
            ]
        )
    )

    objects.append(
        f"""\t\t{target_app} /* Palavra */ = {{
			isa = PBXNativeTarget;
			buildConfigurationList = {uid("cfglist:app")} /* Build configuration list for PBXNativeTarget "Palavra" */;
			buildPhases = (
				{app_sources_phase} /* Sources */,
				{app_frameworks} /* Frameworks */,
				{app_resources_phase} /* Resources */,
				{embed_id} /* Embed Foundation Extensions */,
			);
			buildRules = (
			);
			dependencies = (
				{dep_widget} /* PBXTargetDependency */,
			);
			name = Palavra;
			productName = Palavra;
			productReference = {product_app} /* Palavra.app */;
			productType = "com.apple.product-type.application";
		}};"""
    )
    objects.append(
        f"""\t\t{target_widget} /* PalavraWidget */ = {{
			isa = PBXNativeTarget;
			buildConfigurationList = {uid("cfglist:widget")} /* Build configuration list for PBXNativeTarget "PalavraWidget" */;
			buildPhases = (
				{widget_sources_phase} /* Sources */,
				{widget_frameworks} /* Frameworks */,
				{widget_resources_phase} /* Resources */,
			);
			buildRules = (
			);
			dependencies = (
			);
			name = PalavraWidget;
			productName = PalavraWidget;
			productReference = {product_widget} /* PalavraWidget.appex */;
			productType = "com.apple.product-type.app-extension";
		}};"""
    )
    objects.append(
        f"""\t\t{target_tests} /* PalavraTests */ = {{
			isa = PBXNativeTarget;
			buildConfigurationList = {uid("cfglist:tests")} /* Build configuration list for PBXNativeTarget "PalavraTests" */;
			buildPhases = (
				{test_sources_phase} /* Sources */,
				{test_frameworks} /* Frameworks */,
				{test_resources_phase} /* Resources */,
			);
			buildRules = (
			);
			dependencies = (
				{dep_tests} /* PBXTargetDependency */,
			);
			name = PalavraTests;
			productName = PalavraTests;
			productReference = {product_tests} /* PalavraTests.xctest */;
			productType = "com.apple.product-type.bundle.unit-test";
		}};"""
    )

    objects.append(
        f"""\t\t{project_id} /* Project object */ = {{
			isa = PBXProject;
			attributes = {{
				BuildIndependentTargetsInParallel = 1;
				LastSwiftUpdateCheck = 1600;
				LastUpgradeCheck = 1600;
				TargetAttributes = {{
					{target_app} = {{ CreatedOnToolsVersion = 16.0; }};
					{target_widget} = {{ CreatedOnToolsVersion = 16.0; }};
					{target_tests} = {{ CreatedOnToolsVersion = 16.0; TestTargetID = {target_app}; }};
				}};
			}};
			buildConfigurationList = {uid("cfglist:project")} /* Build configuration list for PBXProject "Palavra" */;
			compatibilityVersion = "Xcode 14.0";
			developmentRegion = "pt-BR";
			hasScannedForEncodings = 0;
			knownRegions = (
				"pt-BR",
				en,
				Base,
			);
			mainGroup = {group_root};
			productRefGroup = {group_products} /* Products */;
			projectDirPath = "";
			projectRoot = "";
			targets = (
				{target_app} /* Palavra */,
				{target_widget} /* PalavraWidget */,
				{target_tests} /* PalavraTests */,
			);
		}};"""
    )

    common = """
				CLANG_ENABLE_MODULES = YES;
				CLANG_ENABLE_OBJC_ARC = YES;
				COPY_PHASE_STRIP = NO;
				DEBUG_INFORMATION_FORMAT = dwarf;
				ENABLE_STRICT_OBJC_MSGSEND = YES;
				GCC_NO_COMMON_BLOCKS = YES;
				IPHONEOS_DEPLOYMENT_TARGET = 17.0;
				SDKROOT = iphoneos;
				SWIFT_VERSION = 5.0;
				TARGETED_DEVICE_FAMILY = 1;
    """

    def config(name: str, ident: str, settings: str) -> None:
        objects.append(
            f"""\t\t{ident} /* {name} */ = {{
			isa = XCBuildConfiguration;
			buildSettings = {{{settings}
			}};
			name = {name};
		}};"""
        )

    config("Debug", uid("cfg:project:debug"), common + """
				ENABLE_TESTABILITY = YES;
				ONLY_ACTIVE_ARCH = YES;
				SWIFT_ACTIVE_COMPILATION_CONDITIONS = DEBUG;
				SWIFT_OPTIMIZATION_LEVEL = "-Onone";
    """)
    config("Release", uid("cfg:project:release"), common + """
				SWIFT_COMPILATION_MODE = wholemodule;
				VALIDATE_PRODUCT = YES;
    """)

    app_settings = """
				ASSETCATALOG_COMPILER_APPICON_NAME = AppIcon;
				ASSETCATALOG_COMPILER_GLOBAL_ACCENT_COLOR_NAME = AccentColor;
				CODE_SIGN_ENTITLEMENTS = Palavra/Palavra.entitlements;
				CODE_SIGN_STYLE = Automatic;
				CURRENT_PROJECT_VERSION = 19;
				GENERATE_INFOPLIST_FILE = NO;
				INFOPLIST_FILE = Palavra/Info.plist;
				LD_RUNPATH_SEARCH_PATHS = "$(inherited) @executable_path/Frameworks";
				MARKETING_VERSION = 0.14.1;
				PRODUCT_BUNDLE_IDENTIFIER = br.com.palavra.ios;
				PRODUCT_NAME = "$(TARGET_NAME)";
				SUPPORTED_PLATFORMS = "iphoneos iphonesimulator";
				SUPPORTS_MACCATALYST = NO;
				SWIFT_EMIT_LOC_STRINGS = YES;
				TARGETED_DEVICE_FAMILY = 1;
    """
    widget_settings = """
				CODE_SIGN_ENTITLEMENTS = PalavraWidget/PalavraWidget.entitlements;
				CODE_SIGN_STYLE = Automatic;
				CURRENT_PROJECT_VERSION = 19;
				GENERATE_INFOPLIST_FILE = NO;
				INFOPLIST_FILE = PalavraWidget/Info.plist;
				LD_RUNPATH_SEARCH_PATHS = "$(inherited) @executable_path/Frameworks @executable_path/../../Frameworks";
				MARKETING_VERSION = 0.14.1;
				PRODUCT_BUNDLE_IDENTIFIER = br.com.palavra.ios.widget;
				PRODUCT_NAME = "$(TARGET_NAME)";
				SKIP_INSTALL = YES;
				SUPPORTED_PLATFORMS = "iphoneos iphonesimulator";
				SWIFT_EMIT_LOC_STRINGS = YES;
				TARGETED_DEVICE_FAMILY = 1;
    """
    test_settings = """
				BUNDLE_LOADER = "$(TEST_HOST)";
				CODE_SIGN_STYLE = Automatic;
				CURRENT_PROJECT_VERSION = 19;
				GENERATE_INFOPLIST_FILE = YES;
				MARKETING_VERSION = 0.14.1;
				PRODUCT_BUNDLE_IDENTIFIER = br.com.palavra.ios.tests;
				PRODUCT_NAME = "$(TARGET_NAME)";
				SUPPORTED_PLATFORMS = "iphoneos iphonesimulator";
				TARGETED_DEVICE_FAMILY = 1;
				TEST_HOST = "$(BUILT_PRODUCTS_DIR)/Palavra.app/$(BUNDLE_EXECUTABLE_FOLDER_PATH)/Palavra";
    """
    config("Debug", uid("cfg:app:debug"), app_settings)
    config("Release", uid("cfg:app:release"), app_settings)
    config("Debug", uid("cfg:widget:debug"), widget_settings)
    config("Release", uid("cfg:widget:release"), widget_settings)
    config("Debug", uid("cfg:tests:debug"), test_settings)
    config("Release", uid("cfg:tests:release"), test_settings)

    def cfglist(name: str, ident: str, debug: str, release: str) -> None:
        objects.append(
            f"""\t\t{ident} /* Build configuration list for {name} */ = {{
			isa = XCConfigurationList;
			buildConfigurations = (
				{debug} /* Debug */,
				{release} /* Release */,
			);
			defaultConfigurationIsVisible = 0;
			defaultConfigurationName = Release;
		}};"""
        )

    cfglist('PBXProject "Palavra"', uid("cfglist:project"), uid("cfg:project:debug"), uid("cfg:project:release"))
    cfglist('PBXNativeTarget "Palavra"', uid("cfglist:app"), uid("cfg:app:debug"), uid("cfg:app:release"))
    cfglist('PBXNativeTarget "PalavraWidget"', uid("cfglist:widget"), uid("cfg:widget:debug"), uid("cfg:widget:release"))
    cfglist('PBXNativeTarget "PalavraTests"', uid("cfglist:tests"), uid("cfg:tests:debug"), uid("cfg:tests:release"))

    body = "\n".join(objects)
    project = f"""// !$*UTF8*$!
{{
	archiveVersion = 1;
	classes = {{
	}};
	objectVersion = 56;
	objects = {{
{body}
	}};
	rootObject = {project_id} /* Project object */;
}}
"""
    out = ROOT / "Palavra.xcodeproj"
    out.mkdir(exist_ok=True)
    (out / "project.pbxproj").write_text(project, encoding="utf-8")

    scheme_dir = out / "xcshareddata" / "xcschemes"
    scheme_dir.mkdir(parents=True, exist_ok=True)
    (scheme_dir / "Palavra.xcscheme").write_text(
        f"""<?xml version="1.0" encoding="UTF-8"?>
<Scheme LastUpgradeVersion = "1600" version = "1.7">
   <BuildAction parallelizeBuildables = "YES" buildImplicitDependencies = "YES">
      <BuildActionEntries>
         <BuildActionEntry buildForTesting = "YES" buildForRunning = "YES" buildForProfiling = "YES" buildForArchiving = "YES" buildForAnalyzing = "YES">
            <BuildableReference BuildableIdentifier = "primary" BlueprintIdentifier = "{target_app}" BuildableName = "Palavra.app" BlueprintName = "Palavra" ReferencedContainer = "container:Palavra.xcodeproj"/>
         </BuildActionEntry>
      </BuildActionEntries>
   </BuildAction>
   <TestAction buildConfiguration = "Debug" selectedDebuggerIdentifier = "Xcode.DebuggerFoundation.Debugger.LLDB" selectedLauncherIdentifier = "Xcode.DebuggerFoundation.Launcher.LLDB" shouldUseLaunchSchemeArgsEnv = "YES">
      <Testables>
         <TestableReference skipped = "NO">
            <BuildableReference BuildableIdentifier = "primary" BlueprintIdentifier = "{target_tests}" BuildableName = "PalavraTests.xctest" BlueprintName = "PalavraTests" ReferencedContainer = "container:Palavra.xcodeproj"/>
         </TestableReference>
      </Testables>
   </TestAction>
   <LaunchAction buildConfiguration = "Debug" selectedDebuggerIdentifier = "Xcode.DebuggerFoundation.Debugger.LLDB" selectedLauncherIdentifier = "Xcode.DebuggerFoundation.Launcher.LLDB" launchStyle = "0" useCustomWorkingDirectory = "NO" ignoresPersistentStateOnLaunch = "NO" debugDocumentVersioning = "YES" debugServiceExtension = "internal" allowLocationSimulation = "YES">
      <BuildableReference BuildableIdentifier = "primary" BlueprintIdentifier = "{target_app}" BuildableName = "Palavra.app" BlueprintName = "Palavra" ReferencedContainer = "container:Palavra.xcodeproj"/>
   </LaunchAction>
   <ProfileAction buildConfiguration = "Release" shouldUseLaunchSchemeArgsEnv = "YES" savedToolIdentifier = "" useCustomWorkingDirectory = "NO" debugDocumentVersioning = "YES">
      <BuildableReference BuildableIdentifier = "primary" BlueprintIdentifier = "{target_app}" BuildableName = "Palavra.app" BlueprintName = "Palavra" ReferencedContainer = "container:Palavra.xcodeproj"/>
   </ProfileAction>
   <AnalyzeAction buildConfiguration = "Debug"/>
   <ArchiveAction buildConfiguration = "Release" revealArchiveInOrganizer = "YES"/>
</Scheme>
""",
        encoding="utf-8",
    )
    print(f"Wrote {out / 'project.pbxproj'}")


if __name__ == "__main__":
    main()
