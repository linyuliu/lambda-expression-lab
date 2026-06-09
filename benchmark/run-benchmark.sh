#!/bin/bash
# ============================================================
# Lambda Expression Lab — 双 JDK 基准测试脚本
#
# 用法：
#   ./run-benchmark.sh              # 自动检测 JDK
#   ./run-benchmark.sh 8            # 强制 JDK 8
#   ./run-benchmark.sh 17           # 强制 JDK 17
#   ./run-benchmark.sh both         # 依次跑 JDK 8 和 JDK 17
# ============================================================

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

# 颜色
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

# ============================================================
# JDK 路径配置（按需修改）
# ============================================================

# macOS Homebrew 默认路径
JDK8_PATHS=(
    "/Library/Java/JavaVirtualMachines/jdk1.8.0_341.jdk/Contents/Home"
    "/Library/Java/JavaVirtualMachines/jdk-8.jdk/Contents/Home"
    "/usr/local/opt/openjdk@8/libexec/openjdk.jdk/Contents/Home"
    "$JAVA_8_HOME"
)

JDK17_PATHS=(
    "/Library/Java/JavaVirtualMachines/jdk-17.jdk/Contents/Home"
    "/usr/local/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
    "$JAVA_17_HOME"
)

find_jdk() {
    local version=$1
    local paths_var="${version}_PATHS[@]"
    for path in "${!paths_var}"; do
        if [ -d "$path" ] && [ -f "$path/bin/java" ]; then
            echo "$path"
            return 0
        fi
    done
    return 1
}

# ============================================================
# 编译和运行
# ============================================================

run_benchmark() {
    local jdk_version=$1
    local jdk_path=$2

    echo ""
    echo -e "${BLUE}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
    echo -e "${BLUE}JDK ${jdk_version} 基准测试${NC}"
    echo -e "${BLUE}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
    echo ""

    if [ -n "$jdk_path" ]; then
        export JAVA_HOME="$jdk_path"
        export PATH="$JAVA_HOME/bin:$PATH"
    fi

    echo -e "JAVA_HOME: ${GREEN}$JAVA_HOME${NC}"
    echo -e "Java 版本: ${GREEN}$($JAVA_HOME/bin/java -version 2>&1 | head -1)${NC}"
    echo ""

    # 编译
    echo -e "${YELLOW}编译中...${NC}"
    mvn clean package -q -Djdk.version="$jdk_version" -DskipTests

    if [ $? -ne 0 ]; then
        echo -e "${RED}编译失败！${NC}"
        return 1
    fi

    echo -e "${GREEN}编译成功！${NC}"
    echo ""

    # 运行基准测试
    echo -e "${YELLOW}运行基准测试（预计 2-3 分钟）...${NC}"
    echo ""

    java -jar target/benchmarks.jar -rf text -rff "result-jdk${jdk_version}.txt"

    echo ""
    echo -e "${GREEN}JDK ${jdk_version} 结果已保存到: result-jdk${jdk_version}.txt${NC}"
}

# ============================================================
# 主逻辑
# ============================================================

MODE=${1:-"auto"}

case "$MODE" in
    8)
        JDK_PATH=$(find_jdk "JDK8")
        if [ -z "$JDK_PATH" ]; then
            echo -e "${YELLOW}未找到 JDK 8，使用当前 JAVA_HOME${NC}"
            JDK_PATH="$JAVA_HOME"
        fi
        run_benchmark "8" "$JDK_PATH"
        ;;
    17)
        JDK_PATH=$(find_jdk "JDK17")
        if [ -z "$JDK_PATH" ]; then
            echo -e "${YELLOW}未找到 JDK 17，使用当前 JAVA_HOME${NC}"
            JDK_PATH="$JAVA_HOME"
        fi
        run_benchmark "17" "$JDK_PATH"
        ;;
    both)
        echo -e "${BLUE}将依次在 JDK 8 和 JDK 17 上运行基准测试${NC}"

        JDK8=$(find_jdk "JDK8")
        JDK17=$(find_jdk "JDK17")

        if [ -n "$JDK8" ]; then
            run_benchmark "8" "$JDK8"
        else
            echo -e "${YELLOW}未找到 JDK 8，跳过${NC}"
        fi

        if [ -n "$JDK17" ]; then
            run_benchmark "17" "$JDK17"
        else
            echo -e "${YELLOW}未找到 JDK 17，跳过${NC}"
        fi

        # 对比结果
        echo ""
        echo -e "${BLUE}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
        echo -e "${BLUE}对比结果${NC}"
        echo -e "${BLUE}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"

        if [ -f "result-jdk8.txt" ]; then
            echo ""
            echo -e "${GREEN}JDK 8 结果:${NC}"
            grep "LambdaParseBenchmark\." result-jdk8.txt | grep -v "^#" | tail -10
        fi

        if [ -f "result-jdk17.txt" ]; then
            echo ""
            echo -e "${GREEN}JDK 17 结果:${NC}"
            grep "LambdaParseBenchmark\." result-jdk17.txt | grep -v "^#" | tail -10
        fi
        ;;
    auto)
        CURRENT_VERSION=$($JAVA_HOME/bin/java -version 2>&1 | head -1)
        echo -e "当前 JDK: ${GREEN}$CURRENT_VERSION${NC}"
        run_benchmark "17" "$JAVA_HOME"
        ;;
    *)
        echo "用法: $0 [8|17|both|auto]"
        exit 1
        ;;
esac

echo ""
echo -e "${GREEN}✅ 基准测试完成！${NC}"
